(() => {
  const script = document.querySelector('#chart-lib');
  const colors = ['#e34358','#f97349','#f6ab2c','#4f8cf2','#10b981'];
  function fallback() {
    if (document.querySelector('.chart-note')) return;
    const note = document.createElement('p');
    note.className = 'chart-note';
    note.textContent = 'Charts unavailable. Showing the underlying figures.';
    document.querySelector('.chart-grid').before(note);
  }
  async function draw() {
    try {
      const data = await (await fetch('/api/v1/charts')).json();
      const render = (id, type, labels, datasets) => {
        const canvas = document.getElementById(id);
        if (!canvas || !labels.length) return;
        canvas.hidden = false;
        new Chart(canvas, {
          type, data:{labels,datasets},
          options:{
            responsive:true, maintainAspectRatio:false, animation:false,
            cutout:type==='doughnut'?'70%':undefined,
            plugins:{legend:{position:type==='doughnut'?'right':'bottom',
              labels:{usePointStyle:true,boxHeight:7,padding:17,color:'#475569'}}},
            scales:type==='doughnut'?{}:{
              x:{grid:{display:false},border:{display:false}},
              y:{beginAtZero:true,grid:{color:'#edf2f7'},border:{display:false},ticks:{callback:v=>'₹'+v}}
            }
          }
        });
        canvas.nextElementSibling.hidden = true;
      };
      render('trend','bar',data.trend.map(x=>x.label),[
        {label:'Net sales',data:data.trend.map(x=>x.revenue),backgroundColor:'#3874eb',borderRadius:5,maxBarThickness:30},
        {label:'Est. gross profit',data:data.trend.map(x=>x.profit),backgroundColor:'#19bd92',borderRadius:5,maxBarThickness:30}
      ]);
      for (const [id, values] of [['expiry-chart',data.distribution],['loss',data.losses]]) {
        const keys = Object.keys(values);
        render(id,'doughnut',keys.map(k=>k.replaceAll('_',' ').toLowerCase()+'  '+values[k]),
          [{data:Object.values(values),backgroundColor:colors,borderWidth:2}]);
      }
      document.querySelector('.chart-note')?.remove();
    } catch {fallback();}
  }
  if (window.Chart) draw();
  else {
    script.addEventListener('load',draw);
    script.addEventListener('error',fallback);
    setTimeout(()=>{ if (!window.Chart) fallback(); },3000);
  }
})();
