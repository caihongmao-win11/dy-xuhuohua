(function () {
  "use strict";
  if (window.__SK__ && window.__SK__.version === "1.0") return true;

  var lastLoginClickAt = 0;
  var ERR_RE = /网络异常|网络错误|操作频繁|请求失败|发送失败|验证码错误|验证码不正确|验证码已失效|验证码失效|验证码过期|请重新输入|账号存在风险|存在风险|账号安全|身份验证|刷脸验证|原设备扫码|验证失败|系统繁忙|稍后再试|稍后重试|格式不正确|请输入正确|登录失败|参数错误|安全验证/;
  var IGNORE_RE = /^(验证码登录|密码登录|扫码登录|获取验证码|登录|请输入手机号|请输入验证码|手机号登录|短信验证码登录)$/;
  var VERIFY_RE = /拖动滑块|按住滑块|滑动验证|请完成安全验证|请完成下列验证|请完成验证|完成验证后|请完成上方验证|请完成图形验证/;
  var IDENTITY_RE = /身份验证|手机刷脸验证|使用原设备扫码|为保障账号安全，请先完成身份验证|请确保为.*本人操作/;

  function clickEl(el) {
    if (!el) return false;
    try {
      var r = el.getBoundingClientRect();
      var x = r.left + r.width / 2;
      var y = r.top + r.height / 2;
      var opt = { bubbles: true, cancelable: true, view: window, clientX: x, clientY: y };
      try { el.dispatchEvent(new MouseEvent("mousemove", opt)); } catch (e) {}
      try { el.dispatchEvent(new MouseEvent("mousedown", opt)); } catch (e) {}
      try { el.dispatchEvent(new MouseEvent("mouseup", opt)); } catch (e) {}
      if (typeof el.click === "function") {
        el.click();
      } else {
        el.dispatchEvent(new MouseEvent("click", opt));
      }
      return true;
    } catch (e) { return false; }
  }

  function setVal(el, val) {
    try {
      var last = el.value;
      var desc = Object.getOwnPropertyDescriptor(HTMLInputElement.prototype, "value");
      if (desc && desc.set) desc.set.call(el, val);
      else el.value = val;
      if (el._valueTracker) {
        try { el._valueTracker.setValue(last); } catch (e) {}
      }
      try {
        el.dispatchEvent(new InputEvent("input", {
          bubbles: true, cancelable: true, data: val, inputType: "insertText"
        }));
      } catch (e) {
        el.dispatchEvent(new Event("input", { bubbles: true }));
      }
      el.dispatchEvent(new Event("change", { bubbles: true }));
    } catch (e) {
      try { el.value = val; } catch (e2) {}
    }
  }

  function getLines() {
    var body = (document.body && document.body.innerText) || "";
    return body.split(/\r?\n/)
      .map(function (x) { return String(x || "").trim(); })
      .filter(function (x) { return x.length > 0; });
  }

  function findError(ls) {
    for (var i = ls.length - 1; i >= 0; i--) {
      var line = ls[i];
      if (line.length > 60) continue;
      if (IGNORE_RE.test(line)) continue;
      if (ERR_RE.test(line)) return line;
    }
    return "";
  }

  function state() {
    var ls = getLines();
    var text = ls.join("\n");
    var url = String(location.href || "");
    var host = String(location.hostname || "");
    var path = String(location.pathname || "");
    var tab = document.querySelector("#douyin_login_comp_mobile_title");
    var scanQr = document.querySelector("#douyin_login_comp_scan_code_qrcode");
    var loginBtn = document.querySelector("#douyin_login_comp_btn_id");
    var phoneInput = document.querySelector("#normal-input");
    var codeInput = document.querySelector("#button-input");
    var btnWrap = document.querySelector("#douyin_login_comp_button_input_id");
    var codeSpan = btnWrap ? btnWrap.querySelector("span") : null;
    var codeBtnText = "";
    if (codeSpan) codeBtnText = (codeSpan.innerText || codeSpan.textContent || "").trim();
    else if (btnWrap) codeBtnText = (btnWrap.innerText || "").trim();

    var hasModal = !!(tab || scanQr || loginBtn || phoneInput);
    var tabsPresent = !!tab;
    var smsTab = !!phoneInput;
    var error = findError(ls);
    var verifyVisible = VERIFY_RE.test(text);
    var needVerify = IDENTITY_RE.test(text);
    var verifyParts = [];
    if (needVerify) {
      for (var vi = 0; vi < ls.length; vi++) {
        var vl = ls[vi];
        if (vl.length > 70) continue;
        if (/身份验证|账号安全|刷脸验证|原设备扫码|本人操作|其他验证方式/.test(vl)) {
          if (verifyParts.indexOf(vl) < 0) verifyParts.push(vl);
        }
        if (verifyParts.length >= 3) break;
      }
    }

    var homeLoginClicked = false;
    // /chat 超时没弹窗时，首页自动点右上角「登录」
    if (!hasModal && !verifyVisible && host.indexOf("douyin.com") >= 0 && !/^\/chat(\/|$)/.test(path)) {
      var now = Date.now();
      if (!lastLoginClickAt || now - lastLoginClickAt > 1800) {
        var els = document.querySelectorAll("button, div, span, a");
        for (var i = 0; i < els.length; i++) {
          var e = els[i];
          var t = (e.innerText || "").trim();
          if (t !== "登录" && t !== "立即登录") continue;
          var r = e.getBoundingClientRect();
          if (r.width < 16 || r.width > 140 || r.height < 14 || r.height > 70) continue;
          if (r.top < 0 || r.top > 240 || r.left < window.innerWidth * 0.35) continue;
          lastLoginClickAt = now;
          clickEl(e);
          homeLoginClicked = true;
          break;
        }
      }
    }

    return {
      url: url,
      host: host,
      readyState: String(document.readyState || ""),
      hasModal: hasModal,
      tabsPresent: tabsPresent,
      smsTab: smsTab,
      phoneValue: phoneInput ? String(phoneInput.value || "") : "",
      codeValue: codeInput ? String(codeInput.value || "") : "",
      codeBtnText: codeBtnText,
      loginBtnText: loginBtn ? String(loginBtn.innerText || "").trim() : "",
      error: error,
      verifyVisible: verifyVisible,
      needVerify: needVerify,
      verifyText: verifyParts.join(" · "),
      homeLoginClicked: homeLoginClicked,
      lines: ls.slice(0, 30).join(" | ")
    };
  }

  function openSmsTab() {
    var tab = document.querySelector("#douyin_login_comp_mobile_title");
    if (!tab) return false;
    clickEl(tab);
    return true;
  }

  function clickSend(phone) {
    var inp = document.querySelector("#normal-input");
    if (!inp) return false;
    clickEl(inp);
    try { inp.focus(); } catch (e) {}
    setVal(inp, phone);
    try { inp.blur(); } catch (e) {}
    // 等 React 处理完手机号输入事件后再点「获取验证码」
    setTimeout(function () {
      var wrap = document.querySelector("#douyin_login_comp_button_input_id");
      if (!wrap) return;
      var span = wrap.querySelector("span");
      clickEl(span || wrap);
    }, 180);
    return true;
  }

  function submit(phone, code) {
    var inp = document.querySelector("#normal-input");
    if (inp) {
      var curDigits = String(inp.value || "").replace(/\D/g, "");
      if (curDigits !== phone) {
        clickEl(inp);
        try { inp.focus(); } catch (e) {}
        setVal(inp, phone);
        try { inp.blur(); } catch (e) {}
      }
    }
    setTimeout(function () {
      var ci = document.querySelector("#button-input");
      if (ci) {
        clickEl(ci);
        try { ci.focus(); } catch (e) {}
        setVal(ci, code);
        try { ci.blur(); } catch (e) {}
      }
      setTimeout(function () {
        var btn = document.querySelector("#douyin_login_comp_btn_id");
        if (btn) clickEl(btn);
      }, 160);
    }, 80);
    return true;
  }

  window.__SK__ = {
    version: "1.0",
    state: state,
    openSmsTab: openSmsTab,
    clickSend: clickSend,
    submit: submit
  };
  return true;
})();