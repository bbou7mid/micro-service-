import { MongoClient, ObjectId } from 'mongodb'

export async function connectDatabase(uri) {
  const client = new MongoClient(uri, { serverSelectionTimeoutMS: 3000 })
  const db = client.db() // le nom de la base est dans l'adresse
  await Promise.all([
    db.collection('questions').createIndex({ courseId: 1 }, { name: 'courseId' }),
    db.collection('questions').createIndex({ eventSent: 1 }, { name: 'eventSent' }),
    db.collection('answers').createIndex({ questionId: 1 }, { name: 'questionId' }),
    db.collection('chat_messages').createIndex({ courseId: 1, sentAt: -1 }, { name: 'courseId_1_sentAt_-1' }),
  ])
  return {
    client,
    db,
    questions: db.collection('questions'),
    answers: db.collection('answers'),
    messages: db.collection('chat_messages'),
    knownCourses: db.collection('known_courses'),
  }
}

/** null si le texte n'est pas un identifiant MongoDB : la recherche donne alors 404. */
export const objectId = (id) => (/^[0-9a-f]{24}$/i.test(id) ? new ObjectId(id) : null)

/** Heure UTC sans le Z final, comme dans les autres services. */
export const dateText = (date) => date.toISOString().slice(0, -1)
