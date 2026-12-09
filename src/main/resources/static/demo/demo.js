'use strict';
let token = null;
const el = id => document.getElementById(id);
async function request(path, method = 'GET', body) {
  if (!path.startsWith('/api/')) throw new Error('Invalid API path');
  const headers = {};
  if (token) headers.Authorization = 'Bearer ' + token;
  if (body !== undefined) headers['Content-Type'] = 'application/json';
  const response = await fetch(path, {method, headers, redirect:'error', body:body === undefined ? undefined : JSON.stringify(body)});
  if (!response.ok) {
    if (response.status === 401) { token = null; updateSession(false); }
    throw new Error('Request failed (' + response.status + ')');
  }
  return response.status === 204 ? null : response.json();
}
function updateSession(active) {
  el('start').disabled = active;
  for (const id of ['score','models','logout']) el(id).disabled = !active;
  el('status').textContent = active ? 'Authenticated · server session active' : 'Not authenticated';
  if (!active) { el('account').textContent = ''; el('result').hidden = true; }
}
el('start').addEventListener('click', async () => {
  el('start').disabled = true;
  try {
    const suffix = crypto.randomUUID();
    const email = 'demo-' + suffix + '@example.invalid';
    const password = 'Demo-' + crypto.randomUUID();
    await request('/api/auth/register','POST',{email,password,displayName:'Synthetic Demo',birthDate:'1990-01-01',gender:'Unspecified',consentGiven:false});
    const login = await request('/api/auth/login','POST',{email,password});
    token = login.token;
    const profile = await request('/api/users/' + login.user.id);
    updateSession(true);
    el('account').textContent = profile.displayName + ' · own profile verified';
  } catch (e) { token = null; updateSession(false); el('status').textContent = e.message; }
});
async function scenario(name) {
  try {
    const result = await request('/api/ai/demo/' + name,'POST');
    el('source').textContent = result.source;
    el('summary').textContent = result.summary;
    const points = el('points');
    points.replaceChildren(...result.points.map(point => {
      const item = document.createElement('li'); item.textContent = point; return item;
    }));
    el('result').hidden = false;
  } catch(e) { el('status').textContent = e.message; }
}
el('score').addEventListener('click',()=>scenario('EXPLAIN_SCORE'));
el('models').addEventListener('click',()=>scenario('COMPARE_MODELS'));
el('logout').addEventListener('click',async ()=>{
  try { await request('/api/auth/logout','POST'); }
  finally { token=null; updateSession(false); }
});
