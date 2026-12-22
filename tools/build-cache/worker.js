// Orbit's Gradle build cache: Gradle's HTTP cache protocol over a private R2 bucket.
// Needs an R2 binding named CACHE and a secret named CACHE_PASSWORD.
const sha256 = async (text) =>
  new Uint8Array(await crypto.subtle.digest("SHA-256", new TextEncoder().encode(text)));

async function isAllowed(request, env) {
  if (!env.CACHE_PASSWORD) return false;
  const given = await sha256(request.headers.get("Authorization") ?? "");
  const wanted = await sha256("Basic " + btoa("gradle:" + env.CACHE_PASSWORD));
  let difference = 0;
  for (let i = 0; i < wanted.length; i++) difference |= given[i] ^ wanted[i];
  return difference === 0;
}

export default {
  async fetch(request, env) {
    if (!(await isAllowed(request, env))) {
      return new Response("Unauthorized", {
        status: 401,
        headers: { "WWW-Authenticate": 'Basic realm="cache"' },
      });
    }
    const key = new URL(request.url).pathname.match(/^\/cache\/([0-9a-f]{32,64})$/)?.[1];
    if (!key) return new Response("Not found", { status: 404 });

    if (request.method === "GET") {
      const entry = await env.CACHE.get(key);
      return entry ? new Response(entry.body) : new Response("Not found", { status: 404 });
    }
    if (request.method === "PUT") {
      await env.CACHE.put(key, request.body);
      return new Response(null, { status: 201 });
    }
    return new Response("Method not allowed", { status: 405 });
  },
};
