import { requireAccount } from './auth.js'
import { dateText, objectId } from './database.js'
import { badRequest, conflict, forbidden, notFound } from './errors.js'

const questionView = (q, answerCount) => ({
  id: q._id.toString(), title: q.title, content: q.content, authorId: q.authorId, courseId: q.courseId,
  createdAt: dateText(q.createdAt), answerCount,
})

const answerView = (a) => ({
  id: a._id.toString(), questionId: a.questionId, content: a.content, authorId: a.authorId,
  createdAt: dateText(a.createdAt), accepted: a.accepted, votes: a.votes,
})

const messageView = (m) => ({
  id: m._id.toString(), courseId: m.courseId, senderId: m.senderId, content: m.content, sentAt: dateText(m.sentAt),
})

/** Regles du forum et du chat. */
export function createForum({ questions, answers, messages }, courses) {
  async function question(id) {
    const found = await questions.findOne({ _id: objectId(id) })
    if (!found) throw notFound(`Question not found with id: ${id}`)
    return found
  }

  async function answer(id) {
    const found = await answers.findOne({ _id: objectId(id) })
    if (!found) throw notFound(`Answer not found with id: ${id}`)
    return found
  }

  return {
    /** L'administrateur modere le forum mais n'y pose pas de question. */
    async ask({ title, content, courseId }, user, authorization) {
      requireAccount(user)
      if (!['STUDENT', 'TEACHER'].includes(user.role)) {
        throw forbidden('Only students and teachers can ask a question')
      }
      if (!await courses.exists(courseId, authorization)) throw badRequest(`Course not found with id: ${courseId}`)
      const created = { title, content, authorId: user.userId, courseId, createdAt: new Date(), eventSent: false }
      await questions.insertOne(created)
      return questionView(created, 0)
    },

    async list(courseId, page, size) {
      const filter = courseId === undefined ? {} : { courseId }
      const [found, total] = await Promise.all([
        questions.find(filter).sort({ createdAt: -1, _id: -1 }).skip(page * size).limit(size).toArray(),
        questions.countDocuments(filter),
      ])
      const counts = await answers.aggregate([
        { $match: { questionId: { $in: found.map((q) => q._id.toString()) } } },
        { $group: { _id: '$questionId', count: { $sum: 1 } } },
      ]).toArray()
      const countOf = new Map(counts.map((c) => [c._id, c.count]))
      return {
        content: found.map((q) => questionView(q, countOf.get(q._id.toString()) ?? 0)),
        page, size, totalElements: total, totalPages: Math.ceil(total / size),
      }
    },

    /** La reponse acceptee d'abord, puis les plus votees. */
    async get(id) {
      const found = await question(id)
      const list = await answers.find({ questionId: found._id.toString() })
        .sort({ accepted: -1, votes: -1, createdAt: 1 }).toArray()
      return { question: questionView(found, list.length), answers: list.map(answerView) }
    },

    async answer(questionId, { content }, user) {
      requireAccount(user)
      const parent = await question(questionId)
      const created = {
        questionId: parent._id.toString(), content, authorId: user.userId, createdAt: new Date(),
        accepted: false, votes: 0, voterIds: [],
      }
      await answers.insertOne(created)
      return answerView(created)
    },

    /** Un seul vote par personne : le controle et l'ajout se font en une operation atomique dans MongoDB. */
    async vote(id, user) {
      requireAccount(user)
      const { _id, authorId } = await answer(id)
      if (authorId === user.userId) throw forbidden('You cannot vote for your own answer')
      const updated = await answers.findOneAndUpdate(
        { _id, voterIds: { $ne: user.userId } },
        { $addToSet: { voterIds: user.userId }, $inc: { votes: 1 } },
        { returnDocument: 'after' },
      )
      if (!updated) {
        await answer(id) // 404 si elle vient d'etre supprimee
        throw conflict('You have already voted for this answer')
      }
      return answerView(updated)
    },

    /** Seul l'auteur de la question choisit la reponse acceptee ; il n'y en a qu'une par question. */
    async accept(id, user) {
      requireAccount(user)
      const { _id, questionId } = await answer(id)
      if ((await question(questionId)).authorId !== user.userId) {
        throw forbidden('Only the author of the question can accept an answer')
      }
      await answers.updateMany({ questionId, accepted: true, _id: { $ne: _id } }, { $set: { accepted: false } })
      await answers.updateOne({ _id }, { $set: { accepted: true } })
      return answerView(await answer(id))
    },

    async remove(id, user) {
      if (!['TEACHER', 'ADMIN'].includes(user.role)) {
        throw forbidden('Only teachers and administrators can delete a question')
      }
      const { _id } = await question(id)
      await questions.deleteOne({ _id })
      await answers.deleteMany({ questionId: _id.toString() })
    },

    async saveMessage(courseId, content, user) {
      const created = { courseId, senderId: user.userId, content, sentAt: new Date() }
      await messages.insertOne(created)
      return messageView(created)
    },

    /** Les derniers messages, du plus ancien au plus recent. */
    async history(courseId, limit) {
      const last = await messages.find({ courseId }).sort({ sentAt: -1, _id: -1 }).limit(limit).toArray()
      return last.reverse().map(messageView)
    },
  }
}
