/** Applies payment lifecycle events with a durable inbox and projection update in one DB transaction. */
export async function applyPaymentEvent(pool, event) {
  if (!event?.eventId || !event?.aggregateId || !event?.eventType || !event?.data) throw new Error('invalid payment event');
  const client = await pool.connect();
  try {
    await client.query('BEGIN');
    const inserted = await client.query(
      `INSERT INTO payment_event_inbox(event_id,event_type,aggregate_id,source_topic,occurred_at,payload)
       VALUES($1,$2,$3,$4,$5,$6::jsonb) ON CONFLICT(event_id) DO NOTHING RETURNING event_id`,
      [event.eventId,event.eventType,event.aggregateId,event.sourceTopic,event.occurredAt,JSON.stringify(event)]
    );
    if (inserted.rowCount === 0) { await client.query('COMMIT'); return { duplicate: true }; }
    if (event.eventType === 'PAYMENT_POSTED' || event.eventType === 'PAYMENT_STATUS_CHANGED') {
      const d = event.data;
      const paymentId = d.paymentId ?? event.aggregateId;
      const reference = d.paymentReference ?? event.subject;
      const amount = Number(d.amountMinor);
      const currency = d.currency;
      const status = d.status ?? (event.eventType === 'PAYMENT_POSTED' ? 'SETTLED' : null);
      if (!/^[0-9a-f-]{36}$/i.test(paymentId) || !reference || !Number.isSafeInteger(amount) || amount <= 0 || !/^[A-Z]{3}$/.test(currency ?? '') || !status)
        throw new Error('payment event data is missing valid paymentId, reference, amountMinor, currency or status');
      const occurred = new Date(event.occurredAt);
      if (Number.isNaN(occurred.valueOf())) throw new Error('invalid event timestamp');
      const upsert = await client.query(
        `INSERT INTO payment_operations_record(payment_id,payment_reference,amount_minor,currency,status,created_at,updated_at,version)
         VALUES($1,$2,$3,$4,$5,$6,$6,0)
         ON CONFLICT(payment_id) DO UPDATE SET status=EXCLUDED.status,updated_at=EXCLUDED.updated_at,version=payment_operations_record.version+1
         WHERE payment_operations_record.updated_at <= EXCLUDED.updated_at
         RETURNING payment_id`, [paymentId,reference,amount,currency,status,occurred]
      );
      if (upsert.rowCount) await client.query(
        `INSERT INTO payment_operations_audit(audit_id,payment_id,actor_id,action,reason,occurred_at)
         VALUES(gen_random_uuid(),$1,'system:payment-event-projection',$2,'Kafka lifecycle event projected',$3)`,
        [paymentId,event.eventType,occurred]
      );
    }
    await client.query('UPDATE payment_event_inbox SET processed_at=NOW() WHERE event_id=$1',[event.eventId]);
    await client.query('COMMIT');
    return { duplicate: false };
  } catch (error) { await client.query('ROLLBACK'); throw error; }
  finally { client.release(); }
}
