// Ordre de priorite : variable d'environnement, puis Config Server, puis valeur par defaut.

/** Lit /{service}/{profil} sur le Config Server. S'il est arrete, MS7 demarre avec ses propres valeurs. */
async function readConfigServer(url, profile) {
  if (!url) return {}
  try {
    const response = await fetch(`${url}/forum-chat/${profile}`, { signal: AbortSignal.timeout(5000) })
    if (!response.ok) throw new Error(`HTTP ${response.status}`)
    const { propertySources } = await response.json()
    console.log(`Configuration lue sur ${url} (${propertySources.length} fichiers)`)
    // la premiere source est la plus prioritaire
    return Object.assign({}, ...propertySources.map((s) => s.source).reverse())
  } catch (e) {
    console.warn(`Config Server indisponible (${e.message}) : valeurs locales utilisees`)
    return {}
  }
}

export async function loadConfig(env = process.env) {
  const remote = await readConfigServer(env.CONFIG_SERVER_URL, env.PROFILE || 'default')
  const get = (variable, property, fallback) => env[variable] || remote[property] || fallback
  const isTrue = (value) => String(value) === 'true'
  return {
    port: Number(env.SERVER_PORT || 8087),
    mongoUri: env.MONGO_URI || 'mongodb://localhost:27017/peerlearn_forum',
    // standalone : MS7 seul ; integrated : appel a MS3 et RabbitMQ
    integrated: env.INTEGRATION_MODE === 'integrated',
    rabbitUrl: `amqp://${env.RABBIT_USER || 'guest'}:${env.RABBIT_PASS || 'guest'}@`
      + `${get('RABBIT_HOST', 'spring.rabbitmq.host', 'localhost')}:${env.RABBIT_PORT || 5672}`,
    eurekaEnabled: isTrue(get('EUREKA_ENABLED', 'eureka.client.enabled', 'false')),
    eurekaUrl: get('EUREKA_URL', 'eureka.client.service-url.defaultZone', 'http://localhost:8761/eureka/').replace(/\/$/, ''),
    courseServiceUrl: env.COURSE_SERVICE_URL || '', // vide = adresse donnee par Eureka
    allowedOrigins: get('CHAT_ALLOWED_ORIGINS', 'chat.allowed-origins', 'http://localhost:3000,http://localhost:5173')
      .split(',').map((origin) => origin.trim()),
    auth: {
      keycloak: isTrue(get('AUTH_KEYCLOAK_ENABLED', 'auth.keycloak.enabled', 'false')),
      issuer: get('KEYCLOAK_ISSUER_URI', 'auth.keycloak.issuer-uri', 'http://localhost:8180/realms/peerlearn'),
      jwksUri: get('KEYCLOAK_JWK_SET_URI', 'auth.keycloak.jwk-set-uri',
        'http://localhost:8180/realms/peerlearn/protocol/openid-connect/certs'),
      secret: env.AUTH_JWT_SECRET || 'peerlearn-dev-secret-key-change-in-production-2026-mt41',
    },
  }
}
