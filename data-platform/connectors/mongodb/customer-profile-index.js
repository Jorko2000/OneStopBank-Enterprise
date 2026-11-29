// MongoDB projection example. This is a read model, never the financial system of record.
import { MongoClient } from 'mongodb';
const client = new MongoClient(process.env.MONGODB_URI ?? 'mongodb://localhost:27017');
await client.connect();
const profiles = client.db('onestopbank_projection').collection('customer_profiles');
await profiles.createIndex({ customerId: 1 }, { unique: true });
await profiles.createIndex({ updatedAt: -1 });
export async function upsertCustomerProfile(event) {
  if (!event.customerId || !event.eventId) throw new Error('customerId and eventId are required');
  await profiles.updateOne({ customerId: event.customerId }, { $set: { displayName: event.displayName, riskTier: event.riskTier, updatedAt: new Date(event.occurredAt) }, $addToSet: { processedEventIds: event.eventId } }, { upsert: true });
}
