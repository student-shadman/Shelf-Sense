'use strict';
(() => {
  const scan=one('#scan'), products=all('.product'), cart=new Map();
  const pay=one('#checkout'), message=one('#message'), discount=one('#discount'), allow=one('#allow');
  let category='', revision=0, timer, quote=null, busy=false;
  const text=(tag,value,cls='')=>{
    const element=document.createElement(tag);
    element.textContent=value;
    element.className=cls;
    return element;
  };
  // Quantities use integer thousandths in the browser. All prices and tax come from the server.
  const units=value=> {
    const [whole,fraction='']=String(value).split('.');
    return BigInt(whole||'0')*1000n+BigInt(fraction.padEnd(3,'0'));
  };
  const decimal=value=>String(value/1000n)+'.'+String(value%1000n).padStart(3,'0');
  const display=value=>new Intl.NumberFormat('en-IN',{style:'currency',currency:'INR'}).format(value);
  const payload=()=>({
    lines:[...cart.values()].map(item=>({productId:item.id,qty:item.qty})),
    discount:discount.value||'0',customer:one('#customer').value,phone:one('#phone').value,
    payment:one('input[name=payment]:checked').value,acceptBestBefore:allow.checked
  });
  function filter(){
    const q=scan.value.trim().toLowerCase();
    for(const el of products) {
      const d=el.dataset;
      el.hidden=Boolean((category && d.category!==category) || !(el.innerText+' '+el.textContent+' '+(d.barcode||'')).toLowerCase().includes(q));
    }
    one('#lookup').textContent=products.some(p=>!p.hidden)?'':'No matching products.';
  }
  function adjust(id,delta){
    const item=cart.get(id);
    const next=units(item.qty)+delta;
    if(next<=0n) cart.delete(id);
    else item.qty=decimal(next);
    render();
  }
  function add(el){
    if(!el || el.disabled) {one('#lookup').textContent='Unavailable. No sellable stock.';return;}
    const d=el.dataset;
    if(!cart.has(d.id)) cart.set(d.id,{...d,qty:'0'});
    adjust(d.id,1000n);
    scan.value='';
    filter();
    scan.focus();
  }
  function render() {
    const container=one('#cart');
    container.replaceChildren();
    if(!cart.size) container.append(text('p','Scan a barcode or select a product to start a sale.','empty'));
    for(const item of cart.values()) {
      const group=text('div','','cart-item');
      const row=text('div','','row');
      const controls=text('div','','counter');
      const minus=text('button','−'), plus=text('button','+'), remove=text('button','×','icon');
      const amount=document.createElement('input');
      amount.type='number';
      amount.min=item.fractional==='true'?'0.001':'1';
      amount.step=amount.min;
      amount.value=item.qty;
      amount.required=true;
      amount.setAttribute('aria-label',item.name+' quantity');
      amount.oninput=()=>{item.qty=amount.value; schedule();};
      minus.onclick=()=>{if(amount.validity.valid) adjust(item.id,-1000n);};
      plus.onclick=()=>{if(amount.validity.valid) adjust(item.id,1000n);};
      remove.onclick=()=>{cart.delete(item.id);render();};
      remove.setAttribute('aria-label','Remove '+item.name);
      controls.append(minus,amount,plus);
      row.append(text('b',item.name),controls,remove);
      const preview=text('small','');
      preview.id='lot-'+item.id;
      group.append(row,preview);
      container.append(group);
    }
    schedule();
  }
  function updatePay(){pay.disabled=busy || !quote || (quote.warning&&!allow.checked);}
  function schedule(){
    clearTimeout(timer);
    const current=++revision;
    quote=null;
    allow.checked=false;
    one('#accept').hidden=true;
    updatePay();
    message.textContent='';
    for(const key of ['subtotal','tax','total']) one('#'+key).textContent=cart.size?'…':'₹0.00';
    for(const el of all('.cart-item small')) el.textContent='';
    if(!cart.size) return;
    if(!discount.validity.valid || all('.counter input').some(i=>!i.validity.valid || !/^\d+(\.\d{1,3})?$/.test(i.value))) {
      message.textContent='Check quantities and discount.';return;
    }
    timer=setTimeout(async()=>{
      try {
        const data=await api('preview',payload());
        if(current!==revision)return;
        quote=data;
        for(const key of ['subtotal','tax','total']) one('#'+key).textContent=display(data[key]);
        for(const line of quote.lines) {
          one('#lot-'+line.productId).textContent='FEFO · '+line.allocations.map(a=>
            a.number+' × '+a.qty+(a.warning?' ⚠ Past Best Before':'')).join(' + ')+' · '+display(line.subtotal)+' + '+line.rate+'% GST';
        }
        one('#accept').hidden=!data.warning;
        updatePay();
      } catch(e) {if(current===revision) message.textContent=e.message;}
    },140);
  }
  async function checkout() {
    if(pay.disabled || busy) return;
    busy=true;
    updatePay();
    const body=payload();
    one('.pos').inert=true;
    try {
      const receipt=await api('checkout',body);
      location.assign('/sales/'+receipt.id+'/invoice');
    } catch(e) {
      one('.pos').inert=false;
      busy=false;
      message.textContent=e.message+' Check sales history before retrying.';
      quote=null;
      updatePay();
    }
  }
  scan.value=params.get('q')||'';
  scan.oninput=filter;
  scan.onkeydown=async e=>{
    if(e.key!=='Enter')return;
    e.preventDefault();
    try {
      const raw=scan.value.trim();
      if(!raw)return;
      let product;
      if(/^\d+$/.test(raw) || raw.startsWith('(')) {
        const match=await api('barcode?code='+encodeURIComponent(raw));
        product=products.find(p=>p.dataset.id===String(match.id));
      } else product=products.find(p=>!p.hidden);
      add(product);
    } catch(err){one('#lookup').textContent=err.message;}
  };
  for(const el of products) el.onclick=()=>add(el);
  for(const el of all('[data-cat]')) el.onclick=()=>{
    category=el.dataset.cat;
    for(const button of all('[data-cat]')) button.classList.toggle('selected',el===button);
    filter();
  };
  one('#reset').onclick=()=>{
    cart.clear();
    discount.value='0';
    one('#customer').value=one('#phone').value='';
    render();
  };
  document.addEventListener('keydown',e=>{if(e.key==='F9'){e.preventDefault();checkout();}});
  pay.onclick=checkout;
  allow.onchange=updatePay;
  discount.oninput=schedule;
  filter();
  render();
})();
