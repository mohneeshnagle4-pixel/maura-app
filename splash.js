(function(){
try{if(sessionStorage.getItem("sp"))return;sessionStorage.setItem("sp","1")}catch(e){}
var css="#sp{position:fixed;top:0;left:0;right:0;bottom:0;z-index:99999;background:radial-gradient(circle at 50% 40%,#0b1440 0,#000 70%);display:flex;flex-direction:column;align-items:center;justify-content:center;font-family:sans-serif;color:#fff;transition:opacity .8s}"
+"#sp .ring{width:170px;height:170px;border-radius:50%;display:flex;align-items:center;justify-content:center;border:5px solid transparent;background:linear-gradient(#050816,#050816) padding-box,conic-gradient(#00e5ff,#7c4dff,#ff2bd6,#00e5ff) border-box;box-shadow:0 0 40px #7c4dff,0 0 80px #00e5ff;opacity:0;transform:scale(.4);animation:rin 1s .2s forwards}"
+"#sp .m{font-size:90px;font-weight:700;opacity:0;animation:fad .8s 1.2s forwards;text-shadow:0 0 20px #00e5ff,0 0 40px #ff2bd6}"
+"#sp .t{opacity:0;margin-top:16px;text-align:center}"
+"#sp .a{font-size:30px;letter-spacing:6px;margin-top:28px;animation:fad .8s 2.2s forwards}"
+"#sp .b{font-size:14px;letter-spacing:4px;color:#9fb4ff;animation:fad .8s 3s forwards}"
+"#sp .c{font-size:16px;color:#c9a7ff;animation:fad .8s 3.8s forwards}"
+"@keyframes rin{to{opacity:1;transform:scale(1)}}@keyframes fad{to{opacity:1}}";
var st=document.createElement("style");st.textContent=css;document.head.appendChild(st);
var d=document.createElement("div");d.id="sp";
d.innerHTML='<div class="ring"><div class="m">M</div></div><div class="t a">MONTY AURA</div><div class="t b">PRODUCED BY MONTY</div><div class="t c">Your Personal AI Universe</div>';
document.body.appendChild(d);
d.onclick=function(){d.remove()};
setTimeout(function(){d.style.opacity=0},5200);
setTimeout(function(){d.remove()},6100);
})();
