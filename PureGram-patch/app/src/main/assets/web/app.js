const T = {
  fa: {
    home:'خانه', filters:'فیلترها', perms:'مجوزها', privacy:'حریم خصوصی', about:'درباره', demo:'آزمایش پوشش', demoDesc:'نمایش پوشش مات بدون نیاز به اینستاگرام یا یوتیوب', demoUnavailable:'برای آزمایش، ابتدا دسترسی‌پذیری PureGram را فعال کن.',
    on:'محافظت روشن است', off:'محافظت خاموش است', noModel:'مدل تشخیص در دسترس نیست؛ فیلتر کار نمی‌کند',
    old:'برای بررسی صفحه به اندروید ۱۱ یا بالاتر نیاز است', noAccess:'مجوز دسترسی‌پذیری لازم است',
    grant:'فعال‌سازی دسترسی', start:'روشن‌کردن محافظت', stop:'خاموش‌کردن محافظت', count:'محتواهای پوشانده‌شده',
    instagram:'محافظت برای اینستاگرام و یوتیوب فعال می‌شود.',
    adult:'محتوای جنسی صریح', adultDesc:'تشخیص محتوای جنسی صریح و بزرگسال',
    suggestive:'محتوای تحریک‌آمیز', suggestiveDesc:'اختیاری؛ احتمال خطای بیشتری دارد',
    violence:'خشونت', graphic:'تصاویر دلخراش', drugs:'مواد و دخانیات', alcohol:'الکل', gambling:'قمار',
    later:'در مدل فعلی تشخیص این دسته وجود ندارد و غیرفعال است',
    note:'لباس شنا، پوشش ورزشی، رقص، آرایش و عکس معمولی افراد به‌تنهایی محتوای صریح نیستند. گزینه تحریک‌آمیز جداگانه و پیش‌فرض خاموش است.',
    priv:'بررسی تصویر صفحه فقط روی همین دستگاه و موقتاً در حافظه انجام می‌شود. PureGram مجوز اینترنت ندارد و تصویرها را ذخیره یا ارسال نمی‌کند. چون تصویر صفحه بررسی می‌شود، ممکن است بخش‌های دیگری از صفحه اینستاگرام یا یوتیوب هم موقتاً در حافظه پردازش شوند.',
    info:'PureGram یک فیلتر کمکی و آزمایشی است، نه محافظت بی‌نقص. تصویر هر ۱٫۵ ثانیه و فقط در چند بخش صفحه بررسی می‌شود. چند عبارت مشخص هم از متن‌هایی که خود برنامه‌ها به دسترس‌پذیری می‌دهند بررسی می‌شوند؛ این قابلیت OCR یا تحلیل معنایی نیست و متن داخل تصویر ویدئو را نمی‌خواند. تشخیص دامنه وب وجود ندارد.',
    categories:'دسته‌بندی‌های قابل تنظیم'
  },
  en: {
    home:'Home', filters:'Filters', perms:'Permissions', privacy:'Privacy', about:'About', demo:'Cover demo', demoDesc:'Preview the matte cover without Instagram or YouTube', demoUnavailable:'Enable PureGram accessibility first to run the demo.',
    on:'Protection is on', off:'Protection is off', noModel:'Classifier unavailable; filtering is inactive',
    old:'Screen scanning requires Android 11 or later', noAccess:'Accessibility permission required',
    grant:'Enable accessibility', start:'Turn protection on', stop:'Turn protection off', count:'Covered items',
    instagram:'Protection works in Instagram and YouTube.',
    adult:'Explicit sexual content', adultDesc:'Explicit adult/sexual imagery',
    suggestive:'Suggestive content', suggestiveDesc:'Optional; may cause more false positives',
    violence:'Violence', graphic:'Graphic imagery', drugs:'Drugs and tobacco', alcohol:'Alcohol', gambling:'Gambling',
    later:'No detector for this category is included; it remains disabled',
    note:'Swimwear, sportswear, dancing, makeup and ordinary photos are not explicit content by themselves. Suggestive content is separate and off by default.',
    priv:'Screen images are processed temporarily in memory on this device. PureGram has no internet permission and does not save or send images. Other visible parts of Instagram or YouTube may also be processed temporarily.',
    info:'PureGram is an experimental assistive filter, not perfect protection. It samples a few screen regions every 1.5 seconds. It also checks a small set of explicit phrases exposed by app accessibility text; this is not OCR or semantic analysis and cannot read text baked into video frames. Website-domain detection is not included.',
    categories:'Selectable categories'
  }
};
let lang='fa', tab='home';
const $=id=>document.getElementById(id);
const categories=[
  {id:'adult',supported:true}, {id:'suggestive',supported:true},
  {id:'violence',supported:false}, {id:'graphic',supported:false},
  {id:'drugs',supported:false}, {id:'alcohol',supported:false}, {id:'gambling',supported:false}
];
function render(){
  const s=JSON.parse(Native.state()), t=T[lang];
  document.documentElement.dir=lang==='fa'?'rtl':'ltr';
  const ready=s.model&&s.supported&&s.access, on=ready&&s.enabled;
  const status=!s.supported?t.old:!s.model?t.noModel:!s.access?t.noAccess:on?t.on:t.off;
  const pages={
    home:`<section class="hero"><div class="mark">◈</div><h2>${status}</h2><p>${t.instagram}</p>${ready?`<button id="power" class="primary">${on?t.stop:t.start}</button>`:''}${s.access?'':`<button id="grant">${t.grant}</button>`}</section>
      <section><strong>${t.count}: ${s.blocked}</strong></section><section><h2>${t.demo}</h2><p class="hint">${t.demoDesc}</p><button id="demo" ${s.demoAvailable?'':'disabled'}>${t.demo}</button></section>`,
    filters:`<section><h2>${t.categories}</h2>${categories.map(c=>`<label class="choice ${c.supported?'':'unavailable'}"><span><strong>${t[c.id]}</strong><small>${c.supported?t[c.id+'Desc']:t.later}</small></span><input type="checkbox" data-category="${c.id}" ${c.supported&&s[c.id==='adult'?'blockAdult':'blockSuggestive']?'checked':''} ${c.supported?'':'disabled'}></label>`).join('')}
      <p class="hint">${t.note}</p></section>`,
    perms:`<section><h2>${t.perms}</h2><p>${s.access?'✓':'✕'} ${t.grant}</p><p>${s.model?'✓': '✕'} ${t.noModel}</p><p>${s.supported?'✓': '✕'} ${t.old}</p>${s.access?'':`<button id="grant">${t.grant}</button>`}</section>`,
    privacy:`<section><h2>${t.privacy}</h2>${t.priv}</section>`,
    about:`<section><h2>PureGram 0.4</h2>${t.info}</section>`
  };
  $('view').innerHTML=pages[tab];
  $('nav').innerHTML=['home','filters','perms','privacy','about'].map(k=>`<button data-tab="${k}" class="${k===tab?'on':''}">${t[k]}</button>`).join('');
  if($('power'))$('power').onclick=()=>{Native.setEnabled(!on);render()};
  if($('grant'))$('grant').onclick=()=>Native.grant();
  if($('demo'))$('demo').onclick=()=>{if(!Native.showDemo())alert(t.demoUnavailable)};
}
document.addEventListener('click',e=>{const d=e.target.dataset;if(e.target.id==='lang'){lang=lang==='fa'?'en':'fa';render()}else if(d.tab){tab=d.tab;render()}});
document.addEventListener('change',e=>{
  if(e.target.dataset.category){Native.setCategory(e.target.dataset.category,e.target.checked);render()}
});
render();
