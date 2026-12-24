const T = {
  fa: {
    home:'خانه', filters:'فیلترها', perms:'مجوزها', privacy:'حریم خصوصی', about:'درباره', demo:'آزمایش پوشش', demoDesc:'نمایش پوشش مات بدون نیاز به اینستاگرام یا یوتیوب', demoUnavailable:'برای آزمایش، ابتدا دسترسی‌پذیری PureGram را فعال کن.',
    on:'محافظت روشن است', off:'محافظت خاموش است', noModel:'مدل‌های لازم هنوز دانلود نشده‌اند', downloadModels:'دانلود مدل‌های لازم (آرشیو مدل تصویر حدود ۱۰۰ مگابایت)', downloading:'در حال دانلود و بررسی مدل‌ها',
    old:'برای بررسی صفحه به اندروید ۱۱ یا بالاتر نیاز است', noAccess:'مجوز دسترسی‌پذیری لازم است',
    grant:'فعال‌سازی دسترسی', start:'روشن‌کردن محافظت', stop:'خاموش‌کردن محافظت', count:'محتواهای پوشانده‌شده',
    instagram:'اکسپلور: پوشاندن محتوای نامناسب با اسکرین‌کپچر. ریلز: خروج از اینستاگرام و نمایش دکمه بازکردن دوباره. یوتیوب: پوشاندن محتوا.',
    adult:'محتوای جنسی صریح', adultDesc:'بررسی متن فارسی و انگلیسی قابل‌مشاهده',
    suggestive:'محتوای تحریک‌آمیز', suggestiveDesc:'عبارت‌های متنی مرتبط؛ احتمال خطا وجود دارد',
    violence:'خشونت', graphic:'تصاویر دلخراش', drugs:'مواد و دخانیات', alcohol:'الکل', gambling:'قمار',
    textOnly:'بررسی متن و نوشته‌های قابل‌مشاهده با OCR؛ تشخیص خود تصویر نیست',
    note:'لباس شنا، پوشش ورزشی، رقص، آرایش و عکس معمولی افراد به‌تنهایی محتوای صریح نیستند. گزینه تحریک‌آمیز جداگانه است.',
    priv:'مدل‌های تشخیص یک‌بار دانلود و در حافظه خصوصی برنامه ذخیره می‌شوند. بررسی تصویر و OCR صفحه فقط روی همین دستگاه و موقتاً در حافظه انجام می‌شود. متن فارسی و انگلیسی داخل تصویر با PaddleOCR استخراج می‌شود؛ هیچ تصویر یا متنی ذخیره یا ارسال نمی‌شود. چون تصویر صفحه بررسی می‌شود، ممکن است بخش‌های دیگری از صفحه اینستاگرام یا یوتیوب هم موقتاً پردازش شوند.',
    info:'PureGram یک فیلتر کمکی و آزمایشی است، نه محافظت بی‌نقص. OCR فارسی/انگلیسی تقریباً هر ۴٫۵ ثانیه یک فریم را می‌خواند و متن قابل‌دسترسی صفحه را هم بررسی می‌کند. هر هفت دسته با عبارت‌های مشخص فارسی و انگلیسی تطبیق داده می‌شوند؛ این تحلیل معنایی یا تشخیص تصویری نیست. نوشته‌های ریز، متحرک، مبهم یا فریم‌های بین نمونه‌برداری ممکن است از دست بروند.',
    categories:'دسته‌بندی‌های قابل تنظیم'
  },
  en: {
    home:'Home', filters:'Filters', perms:'Permissions', privacy:'Privacy', about:'About', demo:'Cover demo', demoDesc:'Preview the matte cover without Instagram or YouTube', demoUnavailable:'Enable PureGram accessibility first to run the demo.',
    on:'Protection is on', off:'Protection is off', noModel:'Required models have not been downloaded yet', downloadModels:'Download required models (image model archive about 100 MB)', downloading:'Downloading and verifying models',
    old:'Screen scanning requires Android 11 or later', noAccess:'Accessibility permission required',
    grant:'Enable accessibility', start:'Turn protection on', stop:'Turn protection off', count:'Covered items',
    instagram:'Explore: cover flagged content using screen capture. Reels: leave Instagram and show a clear reopen button. YouTube: cover flagged content.',
    adult:'Explicit sexual content', adultDesc:'Explicit adult/sexual imagery',
    suggestive:'Suggestive content', suggestiveDesc:'Optional; may cause more false positives',
    violence:'Violence', graphic:'Graphic imagery', drugs:'Drugs and tobacco', alcohol:'Alcohol', gambling:'Gambling',
    textOnly:'OCR text matching only; it does not classify the image itself',
    note:'Swimwear, sportswear, dancing, makeup and ordinary photos are not explicit content by themselves. Suggestive content is a separate filter.',
    priv:'Detection models are downloaded once and stored in app-private storage. Screen images and OCR are processed temporarily in memory on this device. PaddleOCR extracts Persian and English text locally; no image or text is saved or sent. Other visible parts of Instagram or YouTube may also be processed temporarily.',
    info:'PureGram is an experimental assistive filter, not perfect protection. PaddleOCR reads Persian/English text from about one captured frame every 4.5 seconds and also checks accessible on-screen text. All seven categories are matched against phrase lists; this is not semantic or visual image recognition. Small, moving, ambiguous, or between-sample text can be missed.',
    categories:'Selectable categories'
  }
};
let lang='fa', tab='home', setupStep=0;
const $=id=>document.getElementById(id);
const categories=[
  {id:'adult'}, {id:'suggestive'}, {id:'violence'}, {id:'graphic'},
  {id:'drugs'}, {id:'alcohol'}, {id:'gambling'}
];
function renderSetup(s,t){
  document.documentElement.dir=lang==='fa'?'rtl':'ltr';
  const title=lang==='fa'?'راه‌اندازی اولیه PureGram':'Set up PureGram';
  const intro=lang==='fa'?'برای کارکرد فیلتر، این بررسی‌ها و دسترسی‌ها لازم‌اند. همه‌چیز روی همین گوشی انجام می‌شود.':'PureGram needs these checks and permissions. Processing stays on this device.';
  const modelLabel=lang==='fa'?'مدل تشخیص تصویر':'Image classifier';
  const ocrLabel=lang==='fa'?'مدل خواندن متن فارسی و انگلیسی':'Persian/English OCR models';
  const androidLabel=lang==='fa'?'اندروید ۱۱ یا بالاتر':'Android 11 or later';
  const accessLabel=lang==='fa'?'دسترسی‌پذیری PureGram':'PureGram accessibility service';
  const explain=lang==='fa'?'این دسترسی برای دیدن محتوای قابل‌مشاهده در اینستاگرام و یوتیوب و نمایش پوشش روی آن لازم است. اندروید صفحه فعال را موقتاً برای بررسی محلی در اختیار سرویس می‌گذارد. هیچ تصویر یا متنی ارسال یا ذخیره نمی‌شود. فقط اگر خودت تأیید کنی فعال می‌شود.':'This permission lets PureGram inspect visible Instagram and YouTube content and show its cover. Android provides the active screen temporarily for on-device processing. Nothing is uploaded or saved. It is enabled only after your confirmation.';
  const status=(v)=>v?'<b class="good">✓</b>':'<b class="bad">✕</b>';
  const content=setupStep===0
    ? `<section class="hero"><div class="mark">◈</div><h2>${title}</h2><p>${intro}</p><p class="hint">${lang==='fa'?'اینستاگرام و یوتیوب پشتیبانی می‌شوند. مدل‌ها فقط یک‌بار از اینترنت دانلود و در حافظه داخلی برنامه نگهداری می‌شوند.':'Instagram and YouTube are supported. Models are downloaded once and stored on this device.'}</p><button id="setupNext" class="primary">${lang==='fa'?'شروع بررسی':'Start checks'}</button></section>`
    : `<section><h2>${lang==='fa'?'بررسی گوشی و مدل‌ها':'Device and model checks'}</h2>
      <p>${status(s.supported)} ${androidLabel} — Android ${s.androidVersion}</p>
      <p>${status(s.model)} ${modelLabel}</p>
      ${!s.modelDownloading&&(!s.model||!s.ocrModels)?'<button id="setupDownload" class="primary">'+t.downloadModels+'</button>':''}
      ${s.modelDownloading?'<p class="hint">'+t.downloading+': '+s.modelProgress+'%</p>':''}
      ${s.modelError&&!s.modelDownloading?'<p class="bad">'+s.modelError+'</p>':''}
      <p>${status(s.ocrModels)} ${ocrLabel} ${s.ocrModels?'':(lang==='fa'?'(خواندن متن در دسترس نیست؛ فیلتر تصویر همچنان قابل استفاده است)':'(text reading unavailable; image filtering can still work)')}</p>
      <p>${status(s.access)} ${accessLabel}</p>
      <p class="hint">${explain}</p>
      ${!s.access?`<button id="setupGrant" class="primary">${lang==='fa'?'رفتن به تنظیمات دسترسی':'Open accessibility settings'}</button>`:''}
      ${setupStep===1?`<button id="setupNext">${lang==='fa'?'مرحله بعد':'Continue'}</button>`:''}
      ${s.access&&s.model&&s.supported?`<button id="setupFinish" class="primary">${lang==='fa'?'پایان و ورود به برنامه':'Finish setup'}</button>`:''}
      ${!s.supported?`<p class="hint">${lang==='fa'?'این نسخه برای فیلتر زنده به اندروید ۱۱ یا بالاتر نیاز دارد.':'Live filtering requires Android 11 or later.'}</p>`:''}
      ${!s.model?`<p class="hint">${lang==='fa'?'مدل‌ها هنوز دانلود نشده‌اند؛ از دکمه بالا دوباره تلاش کن.':'The models are not downloaded yet. Use the button above to retry.'}</p>`:''}
    </section>`;
  $('view').innerHTML=content;
  $('nav').innerHTML='';
  if($('setupNext'))$('setupNext').onclick=()=>{setupStep=2;render()};
  if($('setupGrant'))$('setupGrant').onclick=()=>Native.grant();
  if($('setupDownload'))$('setupDownload').onclick=()=>{Native.downloadModels();render()};
  if($('setupFinish'))$('setupFinish').onclick=()=>{if(Native.completeSetup()){tab='home';render()}else render()};
}
function render(){
  const s=JSON.parse(Native.state()), t=T[lang];
  if(!s.setupComplete){renderSetup(s,t);return;}
  document.documentElement.dir=lang==='fa'?'rtl':'ltr';
  const ready=s.model&&s.supported&&s.access, on=ready&&s.enabled;
  const status=!s.supported?t.old:!s.model?t.noModel:!s.access?t.noAccess:on?t.on:t.off;
  const pages={
    home:`<section class="hero"><div class="mark">◈</div><h2>${status}</h2><p>${t.instagram}</p>${ready?`<button id="power" class="primary">${on?t.stop:t.start}</button>`:''}${s.access?'':`<button id="grant">${t.grant}</button>`}</section>
      <section><strong>${t.count}: ${s.blocked}</strong></section><section><h2>${t.demo}</h2><p class="hint">${t.demoDesc}</p><button id="demo" ${s.demoAvailable?'':'disabled'}>${t.demo}</button></section>`,
    filters:`<section><h2>${t.categories}</h2>${categories.map(c=>`<label class="choice "><span><strong>${t[c.id]}</strong><small>${t[c.id+'Desc']||t.textOnly}</small></span><input type="checkbox" data-category="${c.id}" ${s['block'+c.id.charAt(0).toUpperCase()+c.id.slice(1)]?'checked':''}></label>`).join('')}
      <p class="hint">${t.note}</p></section>`,
    perms:`<section><h2>${t.perms}</h2><p>${s.access?'✓':'✕'} ${t.grant}</p><p>${s.model?'✓': '✕'} ${t.noModel}</p><p>${s.supported?'✓': '✕'} ${t.old}</p>${s.access?'':`<button id="grant">${t.grant}</button>`}</section>`,
    privacy:`<section><h2>${t.privacy}</h2>${t.priv}</section>`,
    about:`<section><h2>PureGram 0.9</h2>${t.info}</section>`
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

let lastSetupState='';
setInterval(()=>{const s=JSON.parse(Native.state());if(!s.setupComplete){const key=[s.model,s.modelDownloading,s.modelProgress,s.access,s.modelError].join(':');if(key!==lastSetupState){lastSetupState=key;render()}}},1200);
window.addEventListener('focus',()=>render());
document.addEventListener('visibilitychange',()=>{if(!document.hidden)render()});
