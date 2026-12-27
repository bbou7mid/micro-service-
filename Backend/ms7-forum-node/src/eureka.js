import { hostname, networkInterfaces } from 'node:os'

const HEARTBEAT_MS = 30_000

const localAddress = () => Object.values(networkInterfaces()).flat()
  .find((address) => address.family === 'IPv4' && !address.internal)?.address ?? '127.0.0.1'

/** Client Eureka : inscription, signal de vie toutes les 30 s, depart, et adresse des autres services. */
export function createEureka({ eurekaUrl, eurekaEnabled, port }) {
  const ip = localAddress()
  const instanceId = `${hostname()}:forum-chat:${port}`
  const request = (path, options = {}) => fetch(`${eurekaUrl}${path}`, {
    ...options, signal: AbortSignal.timeout(3000),
    headers: { 'Content-Type': 'application/json', Accept: 'application/json' },
  })

  async function register() {
    const response = await request('/apps/FORUM-CHAT', {
      method: 'POST',
      body: JSON.stringify({
        instance: {
          instanceId, hostName: ip, ipAddr: ip, app: 'FORUM-CHAT', status: 'UP',
          vipAddress: 'forum-chat', secureVipAddress: 'forum-chat',
          port: { $: port, '@enabled': 'true' }, securePort: { $: 443, '@enabled': 'false' },
          homePageUrl: `http://${ip}:${port}/`, statusPageUrl: `http://${ip}:${port}/actuator/info`,
          healthCheckUrl: `http://${ip}:${port}/actuator/health`,
          dataCenterInfo: { '@class': 'com.netflix.appinfo.InstanceInfo$DefaultDataCenterInfo', name: 'MyOwn' },
          leaseInfo: { renewalIntervalInSecs: HEARTBEAT_MS / 1000, durationInSecs: 90 },
          metadata: { language: 'nodejs' },
        },
      }),
    })
    if (!response.ok) throw new Error(`HTTP ${response.status}`)
    console.log(`Inscrit dans Eureka : ${instanceId}`)
  }

  let timer
  let registered = false
  let stopped = false
  async function beat() {
    try {
      if (registered) {
        const response = await request(`/apps/FORUM-CHAT/${instanceId}`, { method: 'PUT' })
        registered = response.ok // 404 : Eureka a redemarre, il faut se reinscrire
      }
      if (!registered) {
        await register()
        registered = true
      }
    } catch (e) {
      registered = false
      console.warn(`Eureka indisponible, nouvel essai bientot : ${e.message}`)
    }
    if (!stopped) timer = setTimeout(beat, registered ? HEARTBEAT_MS : 5000)
  }

  const cache = new Map()
  let turn = 0
  return {
    start: async () => { if (eurekaEnabled) await beat() },

    async stop() {
      stopped = true
      clearTimeout(timer)
      if (registered) await request(`/apps/FORUM-CHAT/${instanceId}`, { method: 'DELETE' }).catch(() => {})
    },

    /** Adresse d'un service ; chaque exemplaire est utilise a son tour. */
    async resolve(service) {
      let known = cache.get(service)
      if (!known || Date.now() - known.at > HEARTBEAT_MS) {
        try {
          const response = await request(`/apps/${service.toUpperCase()}`)
          if (!response.ok) throw new Error(`${service} not found in Eureka`)
          const { application } = await response.json()
          const urls = [].concat(application.instance).filter((i) => i.status === 'UP')
            .map((i) => `http://${i.ipAddr}:${i.port.$}`)
          known = { at: Date.now(), urls }
          cache.set(service, known)
        } catch (e) {
          if (!known) throw e // sinon on garde la derniere adresse connue
        }
      }
      if (!known.urls.length) throw new Error(`No instance of ${service}`)
      return known.urls[turn++ % known.urls.length]
    },
  }
}
