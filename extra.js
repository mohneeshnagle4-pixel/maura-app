var old=function(t){document.getElementById("query").value=t;searchNow();};
var modes={
padhai:{bg:"radial-gradient(circle at 50% 30%,#06284a 0,#02060f 60%)",c:"#4db8ff",t:"Padhai mode on. Focus karo."},
chill:{bg:"radial-gradient(circle at 50% 30%,#2a0a4a 0,#07030f 60%)",c:"#ff2bd6",t:"Chill mode on."}};
function setMode(k){var x=modes[k];
document.body.style.background=x.bg;
document.querySelector("h1").style.textShadow="0 0 20px "+x.c+",0 0 40px "+x.c;
document.getElementById("mic").style.background=x.c;
document.getElementById("msg").textContent=x.t}
var box=document.createElement("div");
box.style.cssText="width:88%;text-align:center";
document.body.appendChild(box);
function chips(){var a=JSON.parse(localStorage.getItem("rs")||"[]");
box.innerHTML="";
a.forEach(function(t){var b=document.createElement("button");
b.textContent=t;
b.style.cssText="margin:4px;padding:8px 14px;border-radius:20px;border:1px solid #b026ff;background:rgba(255,255,255,.08);color:#fff";
b.onclick=function(){old(t)};box.appendChild(b)})}
go=function(t){var s=t.toLowerCase();
if(s.indexOf("padhai")>-1||s.indexOf("study")>-1||s.indexOf("पढ़ाई")>-1){setMode("padhai");return}
if(s.indexOf("chill")>-1||s.indexOf("चिल")>-1){setMode("chill");return}
var a=JSON.parse(localStorage.getItem("rs")||"[]").filter(function(x){return x!=t});
a.unshift(t);localStorage.setItem("rs",JSON.stringify(a.slice(0,5)));old(t)};
chips();
var prev=go;
go=function(t){var s=t.toLowerCase().normalize("NFD");
if(s.indexOf("पढ")>-1||s.indexOf("padh")>-1||s.indexOf("study")>-1){setMode("padhai");return}
if(s.indexOf("चिल")>-1||s.indexOf("चील")>-1||s.indexOf("chil")>-1){setMode("chill");return}
prev(t)};
var tabs=JSON.parse(localStorage.getItem("tabs")||'[{"q":""}]'),cur=+localStorage.getItem("cur")||0;
var bar=document.createElement("div");
bar.style.cssText="position:fixed;top:0;left:0;right:0;display:flex;gap:6px;padding:8px;overflow-x:auto;background:rgba(0,0,0,.5);z-index:9";
document.body.appendChild(bar);
function saveT(){localStorage.setItem("tabs",JSON.stringify(tabs));localStorage.setItem("cur",cur)}
function drawT(){bar.innerHTML="";
tabs.forEach(function(x,i){var b=document.createElement("button");
b.textContent=(i+1)+": "+(x.q?x.q.slice(0,10):"Naya");
b.style.cssText="padding:8px 14px;border-radius:14px;border:1px solid #b026ff;color:#fff;white-space:nowrap;background:"+(i==cur?"#b026ff":"rgba(255,255,255,.08)");
b.onclick=function(){openT(i)};bar.appendChild(b)})}
function openT(i){cur=i;saveT();drawT();if(tabs[i].q)prev2(tabs[i].q)}
var prev2=go;
go=function(t){var s=t.toLowerCase();var sh=s.length<16;
var n=s.match(/\d/);
if(sh&&(s.indexOf("naya")>-1||s.indexOf("नया")>-1||s.indexOf("new")>-1)){
if(tabs.length<6){tabs.push({q:""});cur=tabs.length-1}
saveT();drawT();document.getElementById("msg").textContent="Naya tab "+(cur+1);return}
if(sh&&(s.indexOf("band")>-1||s.indexOf("बंद")>-1||s.indexOf("close")>-1)){
if(tabs.length>1){tabs.splice(cur,1);cur=0}else{tabs=[{q:""}]}
saveT();drawT();document.getElementById("msg").textContent="Tab band";return}
if(sh&&n&&(s.indexOf("tab")>-1||s.indexOf("टैब")>-1)){
var i=+n[0]-1;if(i<tabs.length){openT(i)}return}
tabs[cur].q=t;saveT();prev2(t)};
drawT();

var prev3=go;
go=function(t){
if(t.length<20&&(/\d/.test(t)||/नए|नई|नया|न्यू|naya|new/i.test(t)))t=t.replace(/तब|टाइप|टेप/g,"टैब").replace(/नए|नई|न्यू/g,"नया");
prev3(t)};
document.body.style.paddingTop="80px";

var on=false,rec;
function say(m){document.getElementById("msg").textContent=m}
function hear(){
var R=window.SpeechRecognition||window.webkitSpeechRecognition;
rec=new R();rec.lang="hi-IN";
rec.onresult=function(e){var t=e.results[0][0].transcript;
if(/(माइक|mic).*(बंद|band|off)/i.test(t)){on=false;say("Mic off");return}
document.getElementById("query").value=t;go(t)};
rec.onerror=function(e){if(e.error=="not-allowed")on=false};
rec.onend=function(){if(on)setTimeout(hear,400)};
rec.start()}
listen=function(){
if(on){on=false;rec.stop();say("Mic off");return}
on=true;say("Mic on");hear()};
