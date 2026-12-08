'use strict';

const TELEGRAM_URL = 'https://t.me/your_channel';
const MAX_URL = 'https://max.ru/your_channel';

const questions = [
  {question:'Пациентке с хроническим эндометритом и спаечным процессом назначена комплексная терапия. Какой основной фармакологический эффект Лонгидазы обеспечивает патогенетическое действие?',options:['Прямая антибактериальная активность','Ферментативная деполимеризация гликозаминогликанов и противофиброзное действие','Блокада циклооксигеназы-2','Стимуляция синтеза коллагена'],correct:1,explanation:'Лонгидаза — конъюгат гиалуронидазы с азоксимером. Фермент гидролизует гликозаминогликаны матрикса, снижая вязкость и уменьшая фиброз.'},
  {question:'Чем обусловлено длительное сохранение ферментативной активности Лонгидазы по сравнению с нативной гиалуронидазой?',options:['Липосомальной формой','Ковалентным связыванием фермента с полимерным носителем (азоксимером)','Добавлением консервантов','Щелочным pH раствора'],correct:1,explanation:'Конъюгация с азоксимером повышает устойчивость фермента к денатурации. Активность сохраняется до 20 суток, тогда как нативная теряет её за сутки.'},
  {question:'По данным метаанализа (26 исследований, 2111 пациенток) добавление Лонгидазы к терапии ВЗОМТ. Какой эффект на тазовую боль был подтверждён?',options:['RR 1,80 (95% ДИ 1,39–2,32)','RR 0,50 (95% ДИ 0,3–0,7)','Эффект отсутствовал','Эффект был только у пациенток старше 45 лет'],correct:0,explanation:'Добавление Лонгидазы увеличивало вероятность уменьшения тазовой боли (RR 1,80), снижения дисменореи (RR 1,29).'},
  {question:'В исследовании ISLAND INTRA (эндометриоз, болевой синдром) сравнивали монотерапию гестагеном и комбинацию с Лонгидазой. Что показала динамика боли по ВАШ к 30-му дню?',options:['Снижение боли было более выраженным в группе комбинации (−2,5 vs −1,0)','Боль не изменилась','Боль усилилась в группе комбинации','Разницы между группами не было'],correct:0,explanation:'В группе комбинированной терапии снижение уровня боли по ВАШ было более выраженным (−2,5 vs −1,0; p=0,039).'},
  {question:'В РКИ (n=392) у пациентов с легочными последствиями COVID-19 Лонгидаза применялась 71 день. Какой результат получен на 71-й день?',options:['Снижение десатурации при нагрузке на 60% и одышки на 33%','Полное исчезновение симптомов у всех','Ухудшение функции внешнего дыхания','Эффект не отличался от плацебо'],correct:0,explanation:'BA ассоциировалась со снижением доли пациентов с десатурацией при нагрузке на 60% (OR 0,36) и снижением одышки на 33% (OR 0,54).'},
  {question:'У пациенток с хроническим эндометритом на фоне терапии Лонгидазой оценивали экспрессию CD138. Что было выявлено в метаанализе?',options:['Повышение экспрессии CD138','Снижение экспрессии CD138 и улучшение эхографической картины','Отсутствие динамики','Только субъективное улучшение'],correct:1,explanation:'Терапия Лонгидазой ассоциировалась с улучшением эхопризнаков и снижением экспрессии CD138 (маркера плазмоцитарной инфильтрации).'},
  {question:'Какое из перечисленных состояний является противопоказанием к применению Лонгидазы?',options:['Возраст до 18 лет','Хронический простатит','Спаечная болезнь','Постакне'],correct:0,explanation:'В предоставленном исходном материале указано: возраст до 18 лет (нет данных по эффективности и безопасности), а также острые инфекционные состояния без сочетанного применения антимикробных средств. Перед публикацией формулировку необходимо сверить с действующей инструкцией.'},
  {question:'Какое дерматологическое показание к применению Лонгидазы указано в инструкции?',options:['Вульгарные угри II–IV степени с рубцовыми деформациями (постакне)','Псориаз','Атопический дерматит','Розацеа'],correct:0,explanation:'В исходном материале среди показаний указаны вульгарные угри II–IV ст. с рубцовыми деформациями (постакне), а также заболевания с гиперплазией соединительной ткани. Требуется сверка с актуальной инструкцией.'},
  {question:'В каких клинических ситуациях Лонгидаза применяется для увеличения биодоступности антибактериальных препаратов?',options:['Только в пульмонологии','В урологии, гинекологии, хирургии, дерматовенерологии, пульмонологии','Только в дерматологии','Только в хирургии'],correct:1,explanation:'В предоставленном исходном материале перечислены урология, гинекология, хирургия, дерматовенерология и пульмонология. Конкретное применение определяется инструкцией и клинической ситуацией.'},
  {question:'В исследовании ISLAND INTRA использовалась схема: лиофилизат 3000 МЕ в/м 1 раз в 3 дня (10 введений), затем суппозитории 3000 МЕ ректально 1 раз в 5 дней (20 суппозиториев). Какой общий курс?',options:['30 дней + 100 дней','30 дней + 100 дней (20 суппозиториев с интервалом 5 дней)','10 дней','60 дней'],correct:1,explanation:'По приведённой схеме 10 введений с интервалом 3 дня соответствуют примерно 30 дням, затем 20 суппозиториев с интервалом 5 дней — примерно 100 дням. Варианты 1 и 2 в исходных данных дублируют длительность; это редакционная неоднозначность, которую следует исправить перед публикацией.'}
];

const state = {index:0,score:0,answered:false,correct:0};
const $ = (id) => document.getElementById(id);
const questionView = $('question-view');
const resultView = $('result-view');

function renderQuestion(){
  const item = questions[state.index];
  state.answered = false;
  $('question-counter').textContent = `Вопрос ${state.index+1} из ${questions.length}`;
  $('progress-percent').textContent = `${Math.round(((state.index+1)/questions.length)*100)}%`;
  $('progress-fill').style.width = `${((state.index+1)/questions.length)*100}%`;
  $('question-title').textContent = item.question;
  $('answer-list').innerHTML = '';
  $('explanation').hidden = true;
  $('next-button').disabled = true;
  $('next-button').innerHTML = state.index === questions.length-1 ? 'Результат <span>→</span>' : 'Ответить <span>→</span>';
  item.options.forEach((option,index)=>{
    const button = document.createElement('button');
    button.type = 'button';
    button.className = 'answer-option';
    button.innerHTML = `<span class="answer-letter">${String.fromCharCode(65+index)}</span><span></span>`;
    button.querySelector('span:last-child').textContent = option;
    button.addEventListener('click',()=>selectAnswer(index,button));
    $('answer-list').appendChild(button);
  });
}

function selectAnswer(selected,button){
  if(state.answered)return;
  state.answered = true;
  const item = questions[state.index];
  const options = [...$('answer-list').querySelectorAll('.answer-option')];
  options.forEach((option,index)=>{
    option.disabled = true;
    if(index===item.correct)option.classList.add('correct');
    if(index===selected && selected!==item.correct)option.classList.add('incorrect');
  });
  if(selected===item.correct){state.score+=10;state.correct+=1;$('score').textContent=state.score;}
  $('explanation-text').textContent = item.explanation;
  $('explanation').hidden = false;
  $('next-button').disabled = false;
  $('next-button').innerHTML = state.index === questions.length-1 ? 'Завершить <span>→</span>' : 'Далее <span>→</span>';
}

function showResults(){
  questionView.hidden = true;
  resultView.hidden = false;
  $('final-score').textContent = state.correct;
  $('correct-count').textContent = state.correct;
  $('final-percent').textContent = `${Math.round(state.correct/questions.length*100)}%`;
  const messages = state.correct>=9 ? 'Отличный результат. Сильная клиническая подготовка!' : state.correct>=7 ? 'Хороший результат. Есть несколько тем для повторения.' : state.correct>=5 ? 'Неплохая база. Обратите внимание на разборы вопросов.' : 'Это повод вернуться к материалам и пройти челлендж ещё раз.';
  $('result-message').textContent = messages;
  launchConfetti();
}

$('next-button').addEventListener('click',()=>{
  if(!state.answered)return;
  if(state.index<questions.length-1){state.index+=1;renderQuestion();}
  else showResults();
});
$('restart-button').addEventListener('click',()=>{
  state.index=0;state.score=0;state.correct=0;state.answered=false;
  $('score').textContent='0';resultView.hidden=true;questionView.hidden=false;renderQuestion();
  $('quiz-shell').scrollIntoView({behavior:'smooth',block:'center'});
});

function makeQr(target,url){
  const node=$(target);
  if(!node)return;
  if(typeof QRCode==='undefined'){
    node.innerHTML='<span class="qr-fallback">QR<br>CODE</span>';
    return;
  }
  new QRCode(node,{text:url,width:108,height:108,colorDark:'#24243a',colorLight:'#ffffff',correctLevel:QRCode.CorrectLevel.M});
}
function initQrs(){
  makeQr('qr-telegram',TELEGRAM_URL);makeQr('qr-max',MAX_URL);
  makeQr('qr-telegram-bottom',TELEGRAM_URL);makeQr('qr-max-bottom',MAX_URL);
}

function initReveal(){
  const elements=document.querySelectorAll('.reveal');
  if(!('IntersectionObserver' in window)){elements.forEach(el=>el.classList.add('is-visible'));return;}
  const observer=new IntersectionObserver(entries=>entries.forEach(entry=>{
    if(entry.isIntersecting){entry.target.classList.add('is-visible');observer.unobserve(entry.target);}
  }),{threshold:.12,rootMargin:'0px 0px -35px 0px'});
  elements.forEach(el=>observer.observe(el));
}

function initParallax(){
  if(window.matchMedia('(prefers-reduced-motion: reduce)').matches)return;
  const blobs=[...document.querySelectorAll('.ambient')];
  let pointerX=0,pointerY=0,scrollY=0,raf=0;
  window.addEventListener('pointermove',event=>{pointerX=(event.clientX/window.innerWidth-.5)*12;pointerY=(event.clientY/window.innerHeight-.5)*12;request();},{passive:true});
  window.addEventListener('scroll',()=>{scrollY=window.scrollY;request();},{passive:true});
  function request(){if(!raf)raf=requestAnimationFrame(draw);}
  function draw(){blobs.forEach((blob,index)=>{const factor=(index+1)*.12;blob.style.translate=`${pointerX*factor}px ${pointerY*factor-scrollY*.025*factor}px`;});raf=0;}
}

function launchConfetti(){
  if(window.matchMedia('(prefers-reduced-motion: reduce)').matches)return;
  const canvas=$('confetti-canvas'),ctx=canvas.getContext('2d');
  const dpr=Math.min(window.devicePixelRatio||1,2);
  canvas.width=window.innerWidth*dpr;canvas.height=window.innerHeight*dpr;ctx.scale(dpr,dpr);
  const colors=['#786be8','#58b6d0','#f2a6b0','#7ac9a7','#f2c56c'];
  const particles=Array.from({length:115},()=>({x:window.innerWidth*.5+(Math.random()-.5)*160,y:window.innerHeight*.38+(Math.random()-.5)*60,vx:(Math.random()-.5)*7,vy:Math.random()*-8-3,size:Math.random()*6+3,rotation:Math.random()*6,spin:(Math.random()-.5)*.2,color:colors[Math.floor(Math.random()*colors.length)],life:90+Math.random()*40}));
  let frame=0;
  function tick(){ctx.clearRect(0,0,window.innerWidth,window.innerHeight);particles.forEach(p=>{p.x+=p.vx;p.y+=p.vy;p.vy+=.16;p.vx*=.995;p.rotation+=p.spin;p.life--;ctx.save();ctx.translate(p.x,p.y);ctx.rotate(p.rotation);ctx.globalAlpha=Math.max(0,Math.min(1,p.life/25));ctx.fillStyle=p.color;ctx.fillRect(-p.size/2,-p.size/2,p.size,p.size*.65);ctx.restore();});frame++;if(frame<150&&particles.some(p=>p.life>0))requestAnimationFrame(tick);else ctx.clearRect(0,0,canvas.width,canvas.height);}
  requestAnimationFrame(tick);
}

renderQuestion();
initReveal();
initParallax();
if(document.readyState==='loading')document.addEventListener('DOMContentLoaded',initQrs,{once:true});else initQrs();