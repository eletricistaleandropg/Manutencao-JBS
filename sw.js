// Escala JBS — versão oficial 2.3. Cache independente das configurações pessoais.
const CACHE='escala-jbs-oficial-v2-3-20320';
const SCOPE=self.registration.scope;
const APP=new URL('./index.html',SCOPE).href;
const ASSETS=['index.html','web.js','manifest.webmanifest','icon-192.png','icon-512.png'].map(p=>new URL(p,SCOPE).href);
self.addEventListener('install',event=>event.waitUntil(caches.open(CACHE).then(cache=>cache.addAll(ASSETS.map(url=>new Request(url,{cache:'reload'})))).then(()=>self.skipWaiting())));
self.addEventListener('activate',event=>event.waitUntil(caches.keys().then(keys=>Promise.all(keys.filter(k=>k.startsWith('escala-jbs-oficial-')&&k!==CACHE).map(k=>caches.delete(k)))).then(()=>self.clients.claim())));
self.addEventListener('fetch',event=>{
 const request=event.request,url=new URL(request.url);
 if(request.method!=='GET'||url.origin!==self.location.origin||!url.href.startsWith(SCOPE))return;
 // The explicit update query must never be answered by stale app cache.
 if(url.searchParams.has('verificar'))return;
 if(request.mode==='navigate'){
  event.respondWith(fetch(request,{cache:'no-store'}).then(async response=>{
   if(response.ok){const cache=await caches.open(CACHE);await cache.put(APP,response.clone());}
   return response;
  }).catch(async()=>await caches.match(APP)||Response.error()));
  return;
 }
 if(ASSETS.includes(url.href)){event.respondWith(fetch(request).catch(()=>caches.match(request))); }
});
