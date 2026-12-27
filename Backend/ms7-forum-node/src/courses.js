import { unavailable } from './errors.js'

/** Demande a MS3 si un cours existe. Si MS3 est arrete, un cours deja annonce par CourseCreated est accepte. */
export function createCourses({ knownCourses }, { integrated, courseServiceUrl }, eureka) {
  if (!integrated) return { exists: async () => true } // MS7 seul
  return {
    async exists(courseId, authorization) {
      try {
        const url = courseServiceUrl || await eureka.resolve('course-resource')
        const response = await fetch(`${url}/api/courses/${courseId}/exists`, {
          headers: { Authorization: authorization },
          signal: AbortSignal.timeout(3000),
        })
        if (!response.ok) throw new Error(`HTTP ${response.status}`)
        return await response.json() === true
      } catch (e) {
        console.warn(`Course service call failed: ${e.message}`)
        if (await knownCourses.findOne({ _id: courseId })) return true
        throw unavailable('Course service is unavailable')
      }
    },
  }
}
