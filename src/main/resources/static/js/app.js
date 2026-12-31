'use strict';
const one = (s, root=document) => root.querySelector(s);
const all = (s, root=document) => Array.from(root.querySelectorAll(s));
const params = new URLSearchParams(location.search);
// Keep other tills and stock-room actions visible without replacing an in-progress form.
if (one('.alerts, .pos')) {
  const refresh = async () => {
    if (document.hidden) return;
    try {
      const live = await api('availability');
      const badge = one('.alerts b');
      if (badge) {
        badge.textContent = live.urgent + live.reorders;
        const [expiry, reorder] = all('.alerts a');
        expiry.textContent = live.urgent+' expired or critical batches';
        if (reorder) reorder.textContent = live.reorders+' products to reorder';
      }
      const stock = new Map(live.products.map(row=>[String(row.id),row]));
      for (const el of all('.product')) {
        const row = stock.get(el.dataset.id);
        el.disabled = !row || row.qty==='0';
        one('.available',el).textContent = el.disabled?'Unavailable':row.qty+' '+el.dataset.unit+' available';
        if (row) one('.price',el).textContent = '₹'+row.price;
        one('.next',el).textContent = !row?.next?'':row.pastBest?'Past Best Before':'Next date · '+row.next;
        one('.dot',el).className='dot '+(el.disabled?'red':row.next && Date.parse(row.next)-Date.now()<7*86400000?'orange':'green');
      }
      if (badge) badge.removeAttribute('title');
    } catch {
      one('.alerts b')?.setAttribute('title','Refresh failed. Showing previous counts.');
    }
  };
  setInterval(refresh,45000);
  document.addEventListener('visibilitychange',refresh);
}
async function api(path, body) {
  const headers = {Accept:'application/json'};
  if (body) {
    headers['Content-Type']='application/json';
    headers[one('meta[name=_csrf_header]').content]=one('meta[name=_csrf]').content;
  }
  const response=await fetch('/api/v1/'+path,{method:body?'POST':'GET', headers, body:body?JSON.stringify(body):undefined});
  if(response.redirected) throw Error('Session expired. Sign in again.');
  const data=await response.json().catch(()=>null);
  if (!response.ok || !data) throw Error(data?.detail || 'Could not process this request. Check your session and try again.');
  return data;
}

for (const button of all('[data-demo]')) {
  button.onclick=()=>{
    one('#email').value=button.dataset.demo;
    one('#password').value=button.dataset.password;
    one('.access form button').focus();
  };
}
one('#toggle')?.addEventListener('click',()=>document.body.classList.toggle('toggled'));
one('#shade')?.addEventListener('click',()=>document.body.classList.remove('toggled'));
one('#back')?.addEventListener('click',()=>history.back());
one('#print')?.addEventListener('click',()=>window.print());
document.addEventListener('keydown',event=>{
  if ((event.key==='/' || event.key==='F2') &&
      (event.key==='F2' || !event.target.matches('input,textarea,select')) && !one('dialog[open]')) {
    event.preventDefault();
    (one('#scan') || one('[data-search]') || one('.quick input'))?.select();
  }
});
for (const trigger of all('[data-open]')) {
  trigger.onclick=()=>document.getElementById(trigger.dataset.open).showModal();
}
for (const dialog of all('dialog')) {
  const close=document.createElement('button');
  close.className='close icon';
  close.type='button';
  close.textContent='×';
  close.setAttribute('aria-label','Close');
  close.onclick=()=>dialog.close();
  dialog.append(close);
}
const search=one('[data-search]');
if (search) {
  let lot=params.get('batch');
  const filters=all('[data-filter]');
  const rows=all('[data-row]');
  const from=one('[data-from]'), to=one('[data-to]');
  const empty=document.createElement('p');
  empty.className='panel center';
  empty.textContent='No matching records.';
  search.closest('section').append(empty);
  const filter=()=>{
    let count=0;
    const q=search.value.trim().toLowerCase();
    for(const row of rows) {
      const d=row.dataset;
      const text=(row.textContent+' '+(d.extra||'')).toLowerCase();
      row.hidden=(!text.includes(q) || (lot && d.batch!==lot) ||
        filters.some(el=>el.value && !d[el.dataset.filter]?.split('|').includes(el.value)) ||
        (from?.value && d.date<from.value) || (to?.value && d.date>to.value)) ? true:false;
      if(!row.hidden) count++;
    }
    empty.hidden=count>0;
  };
  search.value=params.get('q')||'';
  for(const el of filters) el.value=params.get(el.dataset.filter)||'';
  for(const el of [search,from,to,...filters]) el?.addEventListener('input',filter);
  one('#clear')?.addEventListener('click',()=>{
    lot=null;
    for (const el of [search,...filters]) el.value='';
    history.replaceState({},'',location.pathname);
    filter();
  });
  filter();
}
one('#batch-code')?.addEventListener('keydown',async event=>{
  if(event.key!=='Enter') return;
  event.preventDefault();
  const form=one('#receive form'), info=one('#scan-result');
  try {
    const {id,name,scan}=await api('barcode?code='+encodeURIComponent(event.target.value));
    form.elements.productId.value=id;
    form.elements.number.value=scan.batch || '';
    form.elements.useBy.value=scan.useBy || '';
    form.elements.best.value=scan.bestBefore || '';
    info.textContent=name+' selected';
    form.elements.number.focus();
  } catch(e) {info.textContent=e.message;}
});
