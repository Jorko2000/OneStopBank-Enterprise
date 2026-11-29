import { Kafka, logLevel } from 'kafkajs';
import pg from 'pg';
import { parseBankingEvent } from '../event.js';
import { applyPaymentEvent } from './payment-projection.js';

const brokers=(process.env.KAFKA_BROKERS??'localhost:9092').split(',').map(x=>x.trim()).filter(Boolean);
const topic=process.env.PAYMENT_EVENTS_TOPIC??'banking.payment.events';
const pool=new pg.Pool({connectionString:process.env.DATABASE_URL,max:Number(process.env.PG_POOL_MAX??10)});
const kafka=new Kafka({clientId:'onestopbank-payment-projection',brokers,logLevel:logLevel.INFO});
const consumer=kafka.consumer({groupId:process.env.PAYMENT_PROJECTION_GROUP??'onestopbank-payment-projection'});
let closing=false;
async function shutdown(){if(closing)return;closing=true;try{await consumer.disconnect();}finally{await pool.end();}}
process.on('SIGINT',()=>void shutdown()); process.on('SIGTERM',()=>void shutdown());
await consumer.connect(); await consumer.subscribe({topic,fromBeginning:false});
await consumer.run({autoCommit:false,eachMessage:async({topic,partition,message})=>{
  const event=parseBankingEvent(message.value,topic);
  const result=await applyPaymentEvent(pool,event);
  console.info(JSON.stringify({message:'payment event projected',eventId:event.eventId,duplicate:result.duplicate,partition,offset:message.offset}));
  // KafkaJS commits only after handler returns; DB inbox makes redelivery safe.
}});
