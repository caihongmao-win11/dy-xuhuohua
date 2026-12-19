(function () {
  "use strict";

  var cfg = window.__SPARK_TASK__ || {};
  var message = String(cfg.message || "").trim();
  var maxFriends = parseInt(cfg.maxFriends || "100", 10) || 100;
  var expectedFriends = parseInt(cfg.expectedFriends || "0", 10) || 0;
  if (expectedFriends < 0) expectedFriends = 0;
  if (expectedFriends > maxFriends) expectedFriends = maxFriends;
  var bridge = window.SparkBridge || {};
  var finished = false;
  var skippedGroups = {};
  var skippedGroupNames = [];

  var SEL = {
    item: '[data-e2e="conversation-item"], .conversationConversationItemwrapper',
    title: '.conversationConversationItemtitle, [class*="ConversationItemtitle"]:not([class*="Wrapper"]):not([class*="wrapper"])',
    list: '.conversationConversationListwrapper, [class*="ConversationListwrapper"], [class*="conversationList-wrapper"]',
    editor: 'div[data-slate-editor="true"][contenteditable="true"], div[contenteditable="true"][data-slate-editor], div[contenteditable="true"]',
    searchInput: 'input.semi-input[placeholder="搜索"][type="text"], input.semi-input[placeholder="搜索"], input[placeholder="搜索"], .searchSearchInputinput_box input, .LeftPanelHeadersearch input',
    searchChatBtn: 'div[class*="SearchPanelitemchat_btn"], [class*="chat_btn"], [class*="SearchPanel"] [class*="btn"]',
    streakPanel: '.RightPanelHeadertitleContainer .commonStreaknormalText, [class*="RightPanelHeader"] .commonStreaknormalText, [class*="RightPanel"] [class*="Header"] .commonStreaknormalText'
  };
  // 会话项里的群聊标记（注意排除所有会话头像外层都有的 headImageGroup）
  var GROUP_ITEM_MARKER_SEL = [
    '[aria-label*="群聊"]', '[aria-label*="群成员"]', '[title*="群聊"]', '[title*="群成员"]',
    '[data-e2e*="group"]', '[data-e2e*="Group"]',
    '[data-type="group"]', '[data-chat-type="group"]', '[data-conversation-type="group"]',
    '[class*="isGroup"]', '[class*="GroupTag"]', '[class*="groupTag"]',
    '[class*="GroupIcon"]', '[class*="groupIcon"]', '[class*="GroupBadge"]', '[class*="groupBadge"]',
    '[class*="GroupMember"]', '[class*="groupMember"]'
  ].join(',');
  var GROUP_ONLY_DOM_SEL = [
    '[class*="ConversationInfoGroup"]',
    '[class*="componentsRightPanelgroupTab"]',
    '[class*="RightPanelgroupTab"]',
    '[class*="GroupParticipants"]',
    '[class*="GroupManger"]',
    '[class*="MessageItemGroupNotice"]',
    '[class*="MessageItemGroupInvite"]',
    '[class*="MessageItemGroupAnnouncement"]',
    '[class*="ContentBottomHasReadisGroup"]'
  ].join(',');

  function log(msg) {
    try { if (bridge.onLog) bridge.onLog(String(msg)); } catch (e) {}
  }
  function progress(pct, msg) {
    var p = Math.max(0, Math.min(100, Math.round(Number(pct) || 0)));
    try { if (bridge.onProgress) bridge.onProgress(p, String(msg || "")); } catch (e) {}
  }
  function done(status, msg) {
    if (finished) return;
    finished = true;
    try { if (bridge.onDone) bridge.onDone(status, msg || ""); } catch (e) {}
  }
  function sleep(ms) {
    return new Promise(function (r) { setTimeout(r, ms); });
  }
  function norm(s) {
    return String(s || "").replace(/[\s\u200b\u200c\u200d\ufeff]+/g, "").toLowerCase();
  }
  function visible(el) {
    if (!el) return false;
    try {
      var r = el.getBoundingClientRect();
      if (r.width < 1 || r.height < 1) return false;
      if (r.bottom < -20 || r.top > window.innerHeight + 20) return false;
      var st = window.getComputedStyle(el);
      if (!st) return true;
      if (st.display === "none" || st.visibility === "hidden") return false;
      if (parseFloat(st.opacity || "1") === 0) return false;
      return true;
    } catch (e) { return false; }
  }
  function all(sel, root) {
    try { return Array.prototype.slice.call((root || document).querySelectorAll(sel)); }
    catch (e) { return []; }
  }
  function rendered(el) {
    if (!el) return false;
    try {
      var r = el.getBoundingClientRect();
      if (r.width < 1 || r.height < 1) return false;
      var st = window.getComputedStyle(el);
      if (!st) return true;
      if (st.display === "none" || st.visibility === "hidden") return false;
      if (parseFloat(st.opacity || "1") === 0) return false;
      return true;
    } catch (e) { return false; }
  }
  function visibleAll(sel, root) {
    return all(sel, root).filter(visible);
  }
  function renderedAll(sel, root) {
    return all(sel, root).filter(rendered);
  }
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
      el.dispatchEvent(new MouseEvent("click", opt));
      if (typeof el.click === "function") {
        try { el.click(); } catch (e) {}
      }
      return true;
    } catch (e) { return false; }
  }
  function loginPromptVisible() {
    if (document.querySelector('#douyin_login_comp_scan_code_qrcode')) return true;
    var txt = (document.body && document.body.innerText) || "";
    var hasEditor = visibleAll(SEL.editor).length > 0;
    if (/扫码登录|验证码登录|密码登录|手机号登录|请先登录/.test(txt) && !hasEditor) return true;
    return false;
  }
  async function waitFor(fn, timeoutMs, intervalMs) {
    var start = Date.now();
    var step = intervalMs || 250;
    while (Date.now() - start < timeoutMs) {
      if (finished) return null;
      if (loginPromptVisible()) {
        done("login_required", "抖音网页版登录已失效");
        return null;
      }
      try {
        var v = fn();
        if (v) return v;
      } catch (e) {}
      await sleep(step);
    }
    return null;
  }
  function parseDays(text) {
    var t = String(text || "").trim();
    if (!t) return 0;
    var m = t.match(/(\d+)/);
    if (m) {
      var n = parseInt(m[1], 10);
      if (n > 0 && n < 100000) return n;
    }
    if (t.indexOf("火花") >= 0) return 1;
    return 0;
  }
  function getItemTitle(item) {
    if (!item) return "";
    try {
      var t = item.querySelector(SEL.title);
      if (t) {
        var s = (t.textContent || "").trim();
        if (s) return s;
      }
    } catch (e) {}
    var lines = ((item.innerText || item.textContent || "") + "").split(/\r?\n/)
      .map(function (x) { return x.trim(); })
      .filter(Boolean);
    for (var i = 0; i < lines.length; i++) {
      var line = lines[i];
      if (/^\d{1,2}:\d{2}$/.test(line)) continue;
      if (/^(刚刚|昨天|前天|\d+分钟前|\d+小时前|\d+天前)$/.test(line)) continue;
      if (/^\d+$/.test(line)) continue;
      if (line.length > 40) continue;
      return line;
    }
    return "";
  }
  function rememberSkippedGroup(name) {
    var clean = String(name || "").replace(/\s+/g, " ").trim();
    if (!clean) return false;
    var key = norm(clean);
    if (!key || skippedGroups[key]) return false;
    skippedGroups[key] = true;
    skippedGroupNames.push(clean);
    return true;
  }
  // 抖音群聊会话标题末尾带成员数后缀，例如「同学群 (12)」；普通昵称一般不会以 (N) 结尾。
  function titleLooksLikeGroup(title) {
    var t = String(title || "").replace(/\s+/g, " ").trim();
    if (!t) return false;
    var m = t.match(/[（(]\s*(\d{1,5})\s*(?:人|名)?\s*[）)]\s*$/);
    if (!m) return false;
    var n = parseInt(m[1], 10);
    // 抖音群聊上限 1000 人；限制范围避免把「昵称 (2024)」这类年份误判成群聊
    return n >= 2 && n <= 1000;
  }
  function nodeHasGroupMarker(node) {
    if (!node || node.nodeType !== 1) return false;
    try {
      var attrNames = ["aria-label", "title", "data-e2e", "data-testid", "data-type", "data-chat-type", "data-conversation-type"];
      for (var i = 0; i < attrNames.length; i++) {
        var v = node.getAttribute && node.getAttribute(attrNames[i]);
        if (!v) continue;
        if (/群聊|群成员|group\s*chat|groupchat|conversation[-_\s]?group|^group$/i.test(String(v).trim())) return true;
      }
      if (node.attributes) {
        for (var a = 0; a < node.attributes.length; a++) {
          var attr = node.attributes[a];
          if (!attr) continue;
          var an = String(attr.name || "").toLowerCase();
          var av = String(attr.value || "").trim();
          if (/^data-/.test(an) && /(type|kind|chat|conv|group)/.test(an) && /group|群聊|群成员/i.test(av)) return true;
        }
      }
      var cls = (node.getAttribute && node.getAttribute("class")) || "";
      if (cls && /(?:isGroup|GroupTag|groupTag|GroupIcon|groupIcon|GroupBadge|groupBadge|GroupMember|groupMember|GroupChat|groupChat|groupTagPane)/.test(cls)) return true;
    } catch (e) {}
    return false;
  }
  function getItemAvatarSrc(item) {
    if (!item) return "";
    try {
      var img = item.querySelector('.conversationConversationItemrowArea1 img, [class*="ConversationItemrowArea1"] img, .commonIMAvataravatarContainer img, img.commonConversationIconnoDrag');
      return img ? String(img.getAttribute("src") || img.src || "") : "";
    } catch (e) { return ""; }
  }
  // 真实页面中：好友会话头像在 .commonIMAvataravatarContainer / .semi-avatar 里；
  // 群聊会话则直接在 rowArea1 里放一个 img.commonConversationIconnoDrag（没有头像容器）。
  function hasGroupAvatar(item) {
    if (!item) return false;
    try {
      var row = item.querySelector('.conversationConversationItemrowArea1, [class*="ConversationItemrowArea1"]');
      if (!row) return false;
      var bare = row.querySelector('img.commonConversationIconnoDrag');
      if (!bare) return false;
      var wrapped = row.querySelector('.commonIMAvataravatarContainer, .semi-avatar');
      return !wrapped;
    } catch (e) { return false; }
  }
  function getItemGroupEvidence(item) {
    if (!item) return "";
    try {
      if (hasGroupAvatar(item)) return "群聊头像结构";
      var title = getItemTitle(item);
      if (titleLooksLikeGroup(title)) return "标题带群成员数";
      var titleWrap = item.querySelector('.conversationConversationItemtitleWrapper, [class*="ConversationItemtitleWrapper"]');
      if (titleWrap) {
        var raw = String(titleWrap.innerText || titleWrap.textContent || "").replace(/\s+/g, " ").trim();
        var cleaned = raw.replace(/(?:刚刚|今天|昨天|前天|星期[一二三四五六日天]|\d+\s*(?:秒|分钟|小时|天)前|\d{1,2}:\d{2}|\d{1,2}[-/]\d{1,2}(?:\s+\d{1,2}:\d{2})?)\s*$/i, "").trim();
        if (titleLooksLikeGroup(cleaned) || titleLooksLikeGroup(raw)) return "标题栏带群成员数";
      }
      if (item.querySelector && item.querySelector(GROUP_ITEM_MARKER_SEL)) return "群聊 DOM 标记";
      if (nodeHasGroupMarker(item)) return "群聊属性标记";
    } catch (e) {}
    return "";
  }
  function chatPaneBoundary() {
    var listEl = document.querySelector(SEL.list);
    if (listEl) {
      var lr = listEl.getBoundingClientRect();
      if (lr.width > 60) return lr.right;
    }
    return Math.min(300, (window.innerWidth || 1000) * 0.3);
  }
  function isGroupConversationOpen() {
    try {
      // 1) 左侧当前选中的会话项本身带群聊特征
      var selected = all('.conversationConversationItemcurConversation, [class*="ConversationItemcurConversation"]');
      for (var s = 0; s < selected.length; s++) {
        if (getItemGroupEvidence(selected[s])) return "当前选中的会话项是群聊";
      }
      var boundary = chatPaneBoundary();
      // 2) 右侧聊天标题栏出现群成员数后缀或群聊文字/标记
      var headers = visibleAll('[class*="RightPanelHeadertitleContainer"], [class*="RightPanelHeader"], [data-e2e="chat-title"], [class*="chatHeader"], [class*="ChatHeader"], [class*="chat-header"], [class*="conversationHeader"], [class*="conversation-header"], header');
      for (var i = 0; i < headers.length; i++) {
        var h = headers[i];
        var hr = h.getBoundingClientRect();
        if (hr.width < 40 || hr.left < boundary - 12) continue;
        var ht = String(h.innerText || h.textContent || "").replace(/\s+/g, " ").trim();
        if (titleLooksLikeGroup(ht)) return "右侧标题带群成员数";
        if (ht.length <= 100 && /群聊|群成员|群公告/.test(ht)) return "右侧标题栏显示群聊信息";
        var kids = all("div, span, p, h1, h2, h3, strong, b", h);
        for (var k = 0; k < kids.length; k++) {
          var kt = String(kids[k].innerText || kids[k].textContent || "").trim();
          if (kt && kt.length <= 80 && titleLooksLikeGroup(kt)) return "右侧标题带群成员数";
        }
        if (h.querySelector && h.querySelector(GROUP_ITEM_MARKER_SEL)) return "右侧标题栏有群聊标记";
      }
      // 3) 右侧聊天区域出现群聊专属界面元素
      var markers = renderedAll(GROUP_ONLY_DOM_SEL);
      for (var m = 0; m < markers.length; m++) {
        var mr = markers[m].getBoundingClientRect();
        if (mr.width < 1 || mr.height < 1) continue;
        if (mr.right <= boundary + 4) continue;
        var markerText = String(markers[m].innerText || markers[m].textContent || "").trim();
        if (!markerText && (!markers[m].children || markers[m].children.length === 0)) continue;
        return "右侧出现群聊专属界面";
      }
    } catch (e) {}
    return "";
  }
  function getSparkDaysFromItem(item) {
    if (!item) return 0;
    var best = 0;
    try {
      var els = item.querySelectorAll('.commonStreaknormalText, [class*="commonStreak"], [class*="Streaknormal"], [class*="streak"]');
      for (var i = 0; i < els.length; i++) {
        var el = els[i];
        var d = parseDays(el.textContent || el.innerText || "");
        if (d > best) best = d;
        if (!d) {
          var alt = (el.getAttribute && (el.getAttribute("aria-label") || el.getAttribute("title") || "")) || "";
          if (/火花/.test(alt)) best = Math.max(best, 1);
        }
      }
      var imgs = item.querySelectorAll('img, svg');
      for (var j = 0; j < imgs.length; j++) {
        var alt2 = (imgs[j].getAttribute && (imgs[j].getAttribute("alt") || imgs[j].getAttribute("title") || "")) || "";
        if (/火花|连续/.test(alt2)) best = Math.max(best, 1);
      }
    } catch (e) {}
    return best;
  }
  function readPanelSparkDays() {
    try {
      var els = all(SEL.streakPanel);
      for (var i = 0; i < els.length; i++) {
        var d = parseDays((els[i].textContent || els[i].innerText || "").trim());
        if (d > 0) return d;
      }
      var panels = all('[class*="RightPanelHeadertitleContainer"], [class*="RightPanelHeader"], [class*="RightPanel"] [class*="Header"]');
      for (var p = 0; p < panels.length; p++) {
        var inner = panels[p].querySelectorAll('.commonStreaknormalText, [class*="Streak"], [class*="streak"]');
        for (var k = 0; k < inner.length; k++) {
          var d2 = parseDays(inner[k].textContent || inner[k].innerText || "");
          if (d2 > 0) return d2;
        }
      }
    } catch (e) {}
    return 0;
  }
  function isScrollableBox(el) {
    if (!el) return false;
    try {
      var s = window.getComputedStyle(el);
      var oy = String((s && (s.overflowY || s.overflow)) || "").toLowerCase();
      if (!/(auto|scroll|overlay)/.test(oy)) return false;
      return el.scrollHeight > el.clientHeight + 8 && el.clientHeight > 60;
    } catch (e) { return false; }
  }
  function getListContainer() {
    var items = renderedAll(SEL.item);
    if (!items.length) items = all(SEL.item);
    if (!items.length) {
      var listEl = document.querySelector(SEL.list);
      if (listEl) {
        if (isScrollableBox(listEl)) return listEl;
        var lp = listEl.parentElement;
        while (lp && lp !== document.body && lp !== document.documentElement) {
          if (isScrollableBox(lp)) return lp;
          lp = lp.parentElement;
        }
        return listEl;
      }
      return document.scrollingElement || document.documentElement;
    }
    var sample = items[0];
    var el = sample.parentElement;
    while (el && el !== document.body && el !== document.documentElement) {
      if (isScrollableBox(el)) return el;
      el = el.parentElement;
    }
    // 从最后一个会话项再找一次（部分虚拟列表的结构不同）
    var last = items[items.length - 1];
    el = last && last.parentElement;
    while (el && el !== document.body && el !== document.documentElement) {
      if (isScrollableBox(el)) return el;
      el = el.parentElement;
    }
    // 兜底：页面里包含会话项且可滚动的容器
    var nodes = all('[class*="ConversationList"], [class*="conversationList"], [class*="conversation-list"]');
    for (var i = 0; i < nodes.length; i++) {
      if (all(SEL.item, nodes[i]).length > 0 && isScrollableBox(nodes[i])) return nodes[i];
    }
    try {
      var every = all("div, section, main");
      for (var j = 0; j < every.length; j++) {
        var box = every[j];
        if (!isScrollableBox(box)) continue;
        if (box.querySelector && box.querySelector(SEL.item)) return box;
      }
    } catch (e) {}
    return document.scrollingElement || document.documentElement;
  }
  function collectCandidates(includeOffscreen) {
    var out = [];
    var seen = {};
    var items = includeOffscreen ? renderedAll(SEL.item) : visibleAll(SEL.item);
    for (var i = 0; i < items.length; i++) {
      var item = items[i];
      var title = getItemTitle(item);
      if (!title) continue;
      var days = getSparkDaysFromItem(item);
      var groupEv = getItemGroupEvidence(item);
      if (groupEv) {
        // 群聊会话一律跳过，不参与识别、计数和发送
        var skipName = norm(title) ? title : "空白昵称群聊";
        if (days > 0 && rememberSkippedGroup(skipName)) {
          log("已跳过群聊「" + skipName + "」（" + groupEv + "），不识别群火花");
        }
        continue;
      }
      if (days <= 0) continue;
      var blank = !norm(title);
      var avatar = blank ? getItemAvatarSrc(item) : "";
      var key = blank ? ("blank:" + avatar) : norm(title);
      if (!key || seen[key]) continue;
      seen[key] = true;
      out.push({
        name: title,
        displayName: blank ? "空白昵称好友" : title,
        blank: blank,
        avatar: avatar,
        days: days,
        el: item
      });
    }
    return out;
  }
  function mergeCandidates(allMap, fresh) {
    var added = 0;
    for (var i = 0; i < fresh.length; i++) {
      var c = fresh[i];
      var key = norm(c.name);
      if (!key) key = c.blank ? ("blank:" + (c.avatar || "")) : "";
      if (!key) continue;
      if (!allMap[key]) {
        allMap[key] = {
          name: c.name,
          displayName: c.displayName || c.name,
          blank: !!c.blank,
          avatar: c.avatar || "",
          days: c.days
        };
        added++;
      } else {
        if (c.days > allMap[key].days) allMap[key].days = c.days;
        if (c.displayName && !allMap[key].displayName) allMap[key].displayName = c.displayName;
      }
    }
    return added;
  }
  function fireListWheel(container, pagePx) {
    try {
      var cr = container.getBoundingClientRect();
      var ev = new WheelEvent("wheel", {
        bubbles: true, cancelable: true, deltaY: pagePx, deltaMode: 0,
        clientX: cr.left + Math.min(cr.width / 2, 120),
        clientY: cr.top + Math.max(40, cr.height / 2)
      });
      container.dispatchEvent(ev);
    } catch (e) {}
  }
  function scrollLastItemToEnd() {
    try {
      var items = renderedAll(SEL.item);
      if (items.length > 0) {
        items[items.length - 1].scrollIntoView({ block: "end", inline: "nearest" });
      }
    } catch (e) {}
  }
  async function scanConversationListForSparks() {
    var map = {};
    // 抖音网页版会话列表是分批懒加载的：先等首批/后台数据加载稳定，避免只扫到最初几十条
    try {
      var settleContainer = getListContainer();
      if (settleContainer) {
        var settleStart = Date.now();
        var lastSig = "";
        var stableSince = Date.now();
        while (Date.now() - settleStart < 8000) {
          var sig = settleContainer.scrollHeight + ":" + all(SEL.item).length;
          if (sig !== lastSig) {
            lastSig = sig;
            stableSince = Date.now();
          } else if (Date.now() - stableSince >= 1200) {
            break;
          }
          await sleep(350);
        }
      }
    } catch (e) {}
    mergeCandidates(map, collectCandidates(true));
    log("扫描会话列表（仅识别一对一好友，自动跳过群聊）：当前渲染 " + renderedAll(SEL.item).length + " 个会话，带火花好友 " + Object.keys(map).length + " 位" + (skippedGroupNames.length ? "，已跳过群聊 " + skippedGroupNames.length + " 个" : ""));
    if (expectedFriends > 0) {
      log("已设置火花好友总数：" + expectedFriends + " 位，找齐后立即停止向下翻页");
    } else {
      log("未设置火花好友总数，将向下翻页扫描到列表底部");
    }

    var container = getListContainer();
    if (!container) {
      log("未找到会话列表滚动容器，仅扫描当前已渲染会话");
      return Object.keys(map).map(function (k) { return map[k]; });
    }

    // 回到列表顶部
    try { container.scrollTop = 0; } catch (e) {}
    try { container.dispatchEvent(new Event("scroll", { bubbles: true })); } catch (e) {}
    await sleep(420);
    mergeCandidates(map, collectCandidates(true));

    var pages = 0;
    var reachedTarget = expectedFriends > 0 && Object.keys(map).length >= expectedFriends;
    for (var step = 0; step < 180 && !reachedTarget; step++) {
      var itemsBefore = renderedAll(SEL.item);
      var firstTopBefore = itemsBefore.length ? itemsBefore[0].getBoundingClientRect().top : 0;
      var lastTopBefore = itemsBefore.length ? itemsBefore[itemsBefore.length - 1].getBoundingClientRect().top : 0;
      var topBefore = container.scrollTop;
      var pagePx = Math.max(220, Math.floor(Math.max(container.clientHeight, 300) * 0.82));
      var added = 0;
      var moved = false;

      function pageMoved() {
        var nowItems = renderedAll(SEL.item);
        var f0 = nowItems.length ? nowItems[0].getBoundingClientRect().top : 0;
        var l0 = nowItems.length ? nowItems[nowItems.length - 1].getBoundingClientRect().top : 0;
        return Math.abs(container.scrollTop - topBefore) > 2
          || Math.abs(f0 - firstTopBefore) > 2
          || Math.abs(l0 - lastTopBefore) > 2;
      }

      // 方式 1：直接滚动列表容器（真正滚动的是它时优先用这种，不叠加额外位移）
      try { container.scrollTop = Math.min(container.scrollHeight, topBefore + pagePx); } catch (e) {}
      try { container.dispatchEvent(new Event("scroll", { bubbles: true })); } catch (e) {}
      await sleep(360);
      added += mergeCandidates(map, collectCandidates(true));
      moved = pageMoved();

      // 方式 2：容器没有响应时，派发滚轮事件兼容只监听 wheel 的虚拟列表
      if (!moved) {
        fireListWheel(container, pagePx);
        await sleep(320);
        added += mergeCandidates(map, collectCandidates(true));
        moved = pageMoved();
      }

      // 方式 3：仍没有响应时，把当前最后一个会话滚入视图，兼容真正滚动的是祖先容器
      if (!moved) {
        scrollLastItemToEnd();
        await sleep(360);
        added += mergeCandidates(map, collectCandidates(true));
        moved = pageMoved();
      }

      var topAfter = container.scrollTop;
      var newHeight = container.scrollHeight;
      var atBottom = topAfter + Math.max(container.clientHeight, 1) >= newHeight - 6;
      pages++;

      if (added > 0 || pages === 1 || pages % 3 === 0) {
        log("向下翻页第 " + pages + " 页：累计发现带火花好友 " + Object.keys(map).length + " 位"
          + (added > 0 ? "（新增 " + added + "）" : "")
          + (skippedGroupNames.length ? "，已跳过群聊 " + skippedGroupNames.length + " 个" : ""));
        progress(Math.min(40, 28 + pages), "扫描会话列表第 " + pages + " 页，已发现 " + Object.keys(map).length + " 位火花好友…");
      }

      if (expectedFriends > 0 && Object.keys(map).length >= expectedFriends) {
        reachedTarget = true;
        break;
      }

      if (atBottom) {
        // 到达当前已加载列表底部：列表还会分页懒加载，持续等待并用轻微上下滚动触发加载，
        // 直到长时间没有新会话出现才认为真的到底（避免只识别到前 15 位就提前结束）。
        var waitingTarget = expectedFriends > 0 && Object.keys(map).length < expectedFriends;
        var quietMs = waitingTarget ? 15000 : 9000;
        var waitStart = Date.now();
        var baseHeight = container.scrollHeight;
        var progressed = false;
        var noticeLogged = false;
        while (Date.now() - waitStart < quietMs) {
          await sleep(550);
          var added2 = mergeCandidates(map, collectCandidates(true));
          var heightNow = container.scrollHeight;
          if (expectedFriends > 0 && Object.keys(map).length >= expectedFriends) {
            reachedTarget = true;
            break;
          }
          if (added2 > 0 || heightNow > baseHeight + 4) {
            progressed = true;
            log("会话列表继续加载：累计发现带火花好友 " + Object.keys(map).length + " 位" + (skippedGroupNames.length ? "，已跳过群聊 " + skippedGroupNames.length + " 个" : ""));
            break;
          }
          if (!noticeLogged) {
            log("已到当前已加载列表底部，等待懒加载更多会话…");
            noticeLogged = true;
          }
          // 轻微上滚再回到底部，触发虚拟列表 / 懒加载监听
          try { container.scrollTop = Math.max(0, container.scrollHeight - container.clientHeight - 240); } catch (e) {}
          try { container.dispatchEvent(new Event("scroll", { bubbles: true })); } catch (e) {}
          await sleep(140);
          try { container.scrollTop = container.scrollHeight; } catch (e) {}
          try { container.dispatchEvent(new Event("scroll", { bubbles: true })); } catch (e) {}
          fireListWheel(container, pagePx);
          scrollLastItemToEnd();
        }
        if (reachedTarget) break;
        if (progressed) continue;
        var finalAdded = mergeCandidates(map, collectCandidates(true));
        if (finalAdded > 0) continue;
        break;
      } else if (!moved) {
        var added4 = mergeCandidates(map, collectCandidates(true));
        if (added4 > 0) continue;
        break;
      }
    }

    var result = Object.keys(map).map(function (k) { return map[k]; });
    var skipText = skippedGroupNames.length ? "，已忽略群聊 " + skippedGroupNames.length + " 个" : "";
    if (reachedTarget) {
      log("会话列表扫描完成：已达到设定的 " + expectedFriends + " 位火花好友（实际发现 " + result.length + " 位），共向下翻页 " + pages + " 次，停止继续向下识别" + skipText);
    } else if (expectedFriends > 0 && result.length < expectedFriends) {
      log("会话列表扫描完成：已到列表底部并等待加载，共向下翻页 " + pages + " 次，发现带火花好友 " + result.length + " 位（少于设定的 " + expectedFriends + " 位，请确认「火花好友总数」是否填多或是否有被折叠的会话）" + skipText);
    } else {
      log("会话列表扫描完成：共向下翻页 " + pages + " 次，发现带火花好友 " + result.length + " 位" + skipText);
    }
    try { container.scrollTop = 0; } catch (e) {}
    try { container.dispatchEvent(new Event("scroll", { bubbles: true })); } catch (e) {}
    await sleep(300);
    return result;
  }
  function findConversationByName(name) {
    var n = norm(name);
    if (!n) return null;
    var items = all(SEL.item);
    for (var i = 0; i < items.length; i++) {
      var t = getItemTitle(items[i]);
      if (!t || getItemGroupEvidence(items[i])) continue;
      if (norm(t) === n) return items[i];
    }
    // 放宽：标题包含也算（同样排除群聊）
    for (var j = 0; j < items.length; j++) {
      var t2 = getItemTitle(items[j]);
      if (!t2 || getItemGroupEvidence(items[j])) continue;
      if (norm(t2).indexOf(n) >= 0) return items[j];
    }
    return null;
  }
  function findConversationByCandidate(c) {
    if (!c) return null;
    if (!c.blank) return findConversationByName(c.name);
    var items = all(SEL.item);
    var fallback = null;
    for (var i = 0; i < items.length; i++) {
      var t = getItemTitle(items[i]);
      if (!t || norm(t) || getItemGroupEvidence(items[i])) continue;
      if (!c.avatar || getItemAvatarSrc(items[i]) === c.avatar) return items[i];
      if (!fallback) fallback = items[i];
    }
    return fallback;
  }
  async function findConversationAnywhere(c) {
    var item = findConversationByCandidate(c);
    if (item) {
      try { item.scrollIntoView({ block: "center", inline: "nearest" }); } catch (e) {}
      await sleep(180);
      if (visible(item) || rendered(item)) return item;
    }
    var container = getListContainer();
    if (!container) return item;
    try { container.scrollTop = 0; } catch (e) {}
    try { container.dispatchEvent(new Event("scroll", { bubbles: true })); } catch (e) {}
    await sleep(350);
    for (var step = 0; step < 180; step++) {
      item = findConversationByCandidate(c);
      if (item) {
        try { item.scrollIntoView({ block: "center", inline: "nearest" }); } catch (e) {}
        await sleep(180);
        if (visible(item) || rendered(item)) return item;
      }
      var itemsBefore = renderedAll(SEL.item);
      var firstTopBefore = itemsBefore.length ? itemsBefore[0].getBoundingClientRect().top : 0;
      var lastTopBefore = itemsBefore.length ? itemsBefore[itemsBefore.length - 1].getBoundingClientRect().top : 0;
      var before = container.scrollTop;
      var pagePx = Math.max(220, Math.floor(Math.max(container.clientHeight, 300) * 0.85));
      var moved2 = false;
      function pageMoved2() {
        var nowItems = renderedAll(SEL.item);
        var f0 = nowItems.length ? nowItems[0].getBoundingClientRect().top : 0;
        var l0 = nowItems.length ? nowItems[nowItems.length - 1].getBoundingClientRect().top : 0;
        return Math.abs(container.scrollTop - before) > 2
          || Math.abs(f0 - firstTopBefore) > 2
          || Math.abs(l0 - lastTopBefore) > 2;
      }
      try { container.scrollTop = Math.min(container.scrollHeight, before + pagePx); } catch (e) {}
      try { container.dispatchEvent(new Event("scroll", { bubbles: true })); } catch (e) {}
      await sleep(360);
      moved2 = pageMoved2();
      if (!moved2) {
        fireListWheel(container, pagePx);
        await sleep(320);
        moved2 = pageMoved2();
      }
      if (!moved2) {
        scrollLastItemToEnd();
        await sleep(360);
        moved2 = pageMoved2();
      }
      item = findConversationByCandidate(c);
      if (item) {
        try { item.scrollIntoView({ block: "center", inline: "nearest" }); } catch (e) {}
        await sleep(160);
        return item;
      }
      var atBottom = container.scrollTop + Math.max(container.clientHeight, 1) >= container.scrollHeight - 6;
      if (atBottom) {
        await sleep(450);
        item = findConversationByCandidate(c);
        if (item) {
          try { item.scrollIntoView({ block: "center", inline: "nearest" }); } catch (e) {}
          await sleep(160);
          return item;
        }
        break;
      }
      if (!moved2) break;
    }
    try { container.scrollTop = 0; } catch (e) {}
    try { container.dispatchEvent(new Event("scroll", { bubbles: true })); } catch (e) {}
    await sleep(250);
    return null;
  }
  function setNativeInputValue(inp, value) {
    try {
      var last = inp.value;
      var desc = Object.getOwnPropertyDescriptor(HTMLInputElement.prototype, "value");
      if (desc && desc.set) desc.set.call(inp, value);
      else inp.value = value;
      if (inp._valueTracker) {
        try { inp._valueTracker.setValue(last); } catch (e) {}
      }
      inp.dispatchEvent(new InputEvent("input", {
        bubbles: true, cancelable: true, data: value, inputType: "insertText"
      }));
      inp.dispatchEvent(new Event("change", { bubbles: true }));
    } catch (e) {
      try { inp.value = value; } catch (e2) {}
    }
  }
  async function searchAndOpen(name) {
    var input = visibleAll(SEL.searchInput)[0];
    if (!input) return false;
    log("会话列表中未直接找到「" + name + "」，改用搜索");
    clickEl(input);
    input.focus();
    await sleep(120);
    setNativeInputValue(input, "");
    await sleep(120);
    setNativeInputValue(input, name);
    await sleep(1500);
    var btn = null;
    var tries = 0;
    while (tries < 12 && !btn) {
      var btns = visibleAll(SEL.searchChatBtn);
      for (var i = 0; i < btns.length; i++) {
        var t = (btns[i].textContent || "").trim();
        if (t.indexOf("聊天") >= 0 || t.indexOf("发消息") >= 0 || /chat_btn/.test(btns[i].className || "")) {
          btn = btns[i];
          break;
        }
      }
      if (!btn) { await sleep(300); tries++; }
    }
    if (btn) {
      clickEl(btn);
    } else {
      // 搜索结果项兜底
      var items = visibleAll('[class*="SearchPanelitem"], [class*="search-result"], [class*="SearchPanel"] li');
      for (var j = 0; j < items.length; j++) {
        if (norm(items[j].textContent || "").indexOf(norm(name)) >= 0) {
          clickEl(items[j]);
          break;
        }
      }
    }
    await sleep(1800);
    return true;
  }

  function verifyChatTitle(name) {
    var n = norm(name);
    if (!n) return false;
    var strict = '.RightPanelHeadertitleContainer, [class*="RightPanelHeader"], [data-e2e="chat-title"], [class*="chatHeader"], [class*="chat-header"], [class*="conversationHeader"], [class*="conversation-header"], header';
    var els = visibleAll(strict);
    for (var i = 0; i < els.length; i++) {
      var r = els[i].getBoundingClientRect();
      if (r.width < 40) continue;
      var txt = norm(els[i].innerText || els[i].textContent || "");
      if (txt.indexOf(n) >= 0) return true;
    }
    // 兜底：在右侧顶部区域找与好友名一致的标题文字
    var boundary = 0;
    var listEl = document.querySelector(SEL.list);
    if (listEl) {
      var lr = listEl.getBoundingClientRect();
      if (lr.width > 60) boundary = lr.right;
    }
    if (!boundary) boundary = Math.min(300, window.innerWidth * 0.3);
    var h = window.innerHeight || 720;
    var allEls = visibleAll("div, span, p, h1, h2, h3, strong, b");
    for (var k = 0; k < allEls.length; k++) {
      var e = allEls[k];
      var text = (e.innerText || e.textContent || "").trim();
      if (!text || text.length > name.length + 12) continue;
      if (norm(text).indexOf(n) < 0) continue;
      var rect = e.getBoundingClientRect();
      if (rect.left < boundary - 6) continue;
      if (rect.top > h * 0.4) continue;
      if (rect.width < 12 || rect.height < 10) continue;
      if (rect.width > window.innerWidth * 0.8 && rect.height > h * 0.25) continue;
      return true;
    }
    return false;
  }
  function verifyBlankChatTitle() {
    try {
      // 空白昵称（仅零宽字符/空格）好友：通过选中会话项或右侧标题确认
      var selected = all('.conversationConversationItemcurConversation, [class*="ConversationItemcurConversation"]');
      for (var s = 0; s < selected.length; s++) {
        var t = getItemTitle(selected[s]);
        if (t && !norm(t) && !getItemGroupEvidence(selected[s])) return true;
      }
      var titles = visibleAll('.RightPanelHeadertitle');
      for (var i = 0; i < titles.length; i++) {
        var raw = String(titles[i].innerText || titles[i].textContent || "");
        if (raw && !norm(raw)) return true;
      }
    } catch (e) {}
    return false;
  }
  function editText(el) {
    if (!el) return "";
    return el.innerText || el.textContent || "";
  }
  function findEditor() {
    var list = visibleAll(SEL.editor).filter(function (el) {
      var r = el.getBoundingClientRect();
      if (r.width < 80 || r.height < 14) return false;
      if (r.top < window.innerHeight * 0.32 && r.height < 50) return false;
      return true;
    });
    if (!list.length) return null;
    list.sort(function (a, b) {
      return b.getBoundingClientRect().top - a.getBoundingClientRect().top;
    });
    return list[0];
  }
  function fireKey(el, type, key, shift) {
    try {
      el.dispatchEvent(new KeyboardEvent(type, {
        key: key,
        code: key === "Enter" ? "Enter" : "",
        keyCode: key === "Enter" ? 13 : 0,
        which: key === "Enter" ? 13 : 0,
        shiftKey: !!shift,
        bubbles: true,
        cancelable: true,
        composed: true
      }));
    } catch (e) {}
  }
  function triggerEnter(el) {
    fireKey(el, "keydown", "Enter", false);
    fireKey(el, "keypress", "Enter", false);
    fireKey(el, "keyup", "Enter", false);
  }
  function triggerShiftEnter(el) {
    fireKey(el, "keydown", "Enter", true);
    fireKey(el, "keypress", "Enter", true);
    fireKey(el, "keyup", "Enter", true);
  }
  async function fillEditor(editor) {
    if (!editor) return false;
    var target = norm(message);
    clickEl(editor);
    try { editor.focus(); } catch (e) {}
    await sleep(120);
    try {
      document.execCommand("selectAll");
      document.execCommand("delete");
    } catch (e) {}
    if ((editor.textContent || "").trim() !== "") {
      try {
        editor.innerHTML = "<br>";
        editor.dispatchEvent(new Event("input", { bubbles: true }));
      } catch (e) {}
    }
    await sleep(100);
    var lines = message.split(/\r?\n/);
    for (var i = 0; i < lines.length; i++) {
      var line = lines[i];
      if (document.activeElement !== editor) {
        try { editor.focus(); } catch (e) {}
      }
      try {
        var sel = window.getSelection();
        var range = document.createRange();
        range.selectNodeContents(editor);
        range.collapse(false);
        sel.removeAllRanges();
        sel.addRange(range);
      } catch (e) {}
      if (line.length > 0) {
        var ok = false;
        try { ok = document.execCommand("insertText", false, line); } catch (e) { ok = false; }
        if (!ok) {
          try {
            var tn = document.createTextNode(line);
            var range2 = document.createRange();
            range2.selectNodeContents(editor);
            range2.collapse(false);
            range2.insertNode(tn);
            editor.dispatchEvent(new InputEvent("input", {
              bubbles: true, cancelable: true, data: line, inputType: "insertText"
            }));
          } catch (e) {}
        }
      }
      if (i < lines.length - 1) {
        await sleep(80);
        triggerShiftEnter(editor);
        await sleep(80);
      }
    }
    editor.dispatchEvent(new Event("change", { bubbles: true }));
    await sleep(450);
    var got = norm(editText(editor));
    if (got.indexOf(target) >= 0) {
      log("文案已写入输入框");
      return true;
    }
    // 兜底：paste 事件
    try {
      var dt = new DataTransfer();
      dt.setData("text/plain", message);
      editor.dispatchEvent(new ClipboardEvent("paste", {
        bubbles: true, cancelable: true, clipboardData: dt
      }));
      await sleep(450);
      if (norm(editText(editor)).indexOf(target) >= 0) {
        log("文案已通过 paste 写入输入框");
        return true;
      }
    } catch (e) {}
    return false;
  }
  function findSendButton() {
    var labels = ["发送", "Send"];
    var sels = ['[data-e2e="chat-send"]', '[data-e2e*="send"]', 'button', '[role="button"]', 'div[class*="send"]', 'span[class*="send"]'];
    for (var i = 0; i < sels.length; i++) {
      var list = visibleAll(sels[i]);
      for (var j = 0; j < list.length; j++) {
        var el = list[j];
        var text = (el.innerText || el.textContent || "").trim();
        var label = (el.getAttribute && (el.getAttribute("aria-label") || "")) || "";
        var matched = false;
        for (var k = 0; k < labels.length; k++) {
          if (text === labels[k] || label.indexOf(labels[k]) >= 0) { matched = true; break; }
        }
        if (!matched) continue;
        var r = el.getBoundingClientRect();
        if (r.width < 18 || r.height < 14) continue;
        if (el.disabled || el.getAttribute("aria-disabled") === "true") continue;
        return el;
      }
    }
    return null;
  }
  async function sendMessage(editor) {
    var target = norm(message);
    triggerEnter(editor);
    await sleep(1300);
    var after = norm(editText(editor));
    if (after.indexOf(target) < 0) {
      log("Enter 发送后输入框已清空");
      return true;
    }
    // Enter 未生效时尝试点击发送按钮
    var btn = findSendButton();
    if (btn) {
      log("Enter 未清空输入框，改为点击发送按钮");
      clickEl(btn);
      await sleep(1000);
      after = norm(editText(editor));
      if (after.indexOf(target) < 0) return true;
    }
    await sleep(700);
    after = norm(editText(editor));
    return after.indexOf(target) < 0;
  }
  function diagnose() {
    try {
      log("页面诊断：url=" + String(location.href || "").slice(0, 100));
      log("页面诊断：items=" + all(SEL.item).length
        + " inputs=" + all("input").length
        + " buttons=" + all("button,[role='button']").length
        + " editors=" + all(SEL.editor).length
        + " streak=" + all('.commonStreaknormalText, [class*="Streak"]').length);
      var body = (document.body && document.body.innerText) || "";
      log("页面文本片段：" + body.replace(/\s+/g, " ").slice(0, 160));
    } catch (e) {}
  }

  var globalTimer = setTimeout(function () {
    if (finished) return;
    diagnose();
    done("error", "自动识别/发送超时，请查看页面诊断日志");
  } , 840000);

  (async function main() {
    if (!message) {
      done("error", "今日文案为空");
      return;
    }
    log("续火花自动识别已启动（无需填写好友名，自动跳过群聊）");
    progress(20, "正在等待聊天页就绪…");
    if (loginPromptVisible()) {
      done("login_required", "需要重新登录抖音网页版");
      return;
    }

    // 1. 等待聊天页加载（会话列表或输入框）
    var ready = await waitFor(function () {
      return visibleAll(SEL.item).length > 0 || findEditor();
    }, 18000, 350);
    if (finished) return;
    if (!ready) {
      diagnose();
      done("error", "聊天页未加载完成，请检查网络或重新登录");
      return;
    }
    if (loginPromptVisible()) {
      done("login_required", "需要重新登录抖音网页版");
      return;
    }
    log("聊天页已就绪，开始识别带火花的一对一好友会话…");
    progress(28, "聊天页已就绪，正在扫描会话列表…");

    // 2. 自动识别：扫描会话列表里的火花标识（.commonStreaknormalText 天数）
    var candidates = await scanConversationListForSparks();
    if (finished) return;

    // 3. 兜底识别：会话列表没有火花标识时，依次打开最近会话，读取右侧标题栏火花天数
    if (!candidates.length) {
      log("会话列表未发现火花标识，尝试逐个检查最近会话的右侧火花天数（自动跳过群聊）");
      progress(31, "正在逐个检查最近会话的火花状态…");
      var items = visibleAll(SEL.item).slice(0, 6);
      for (var i = 0; i < items.length; i++) {
        if (finished) return;
        var nm = getItemTitle(items[i]);
        if (!nm) continue;
        var fallbackGroupEv = getItemGroupEvidence(items[i]);
        if (fallbackGroupEv) {
          if (rememberSkippedGroup(nm)) log("已跳过群聊「" + nm + "」，不识别群火花");
          continue;
        }
        clickEl(items[i]);
        await sleep(1100);
        var openGroupEv = isGroupConversationOpen();
        if (openGroupEv) {
          if (rememberSkippedGroup(nm)) log("已跳过群聊「" + nm + "」（" + openGroupEv + "），不识别群火花");
          continue;
        }
        var d = readPanelSparkDays();
        if (d > 0) {
          log("检测到火花好友：「" + nm + "」连续 " + d + " 天");
          candidates.push({ name: nm, days: d });
        }
      }
      // 去重
      var seen = {};
      candidates = candidates.filter(function (c) {
        var k = norm(c.name);
        if (!k || seen[k]) return false;
        seen[k] = true;
        return true;
      });
    }

    if (finished) return;
    if (!candidates.length) {
      diagnose();
      var onlyGroupNote = skippedGroupNames.length ? "（已忽略群聊 " + skippedGroupNames.length + " 个）" : "";
      done("error", "未自动识别到一对一好友的火花会话：请确认聊天列表中有火花好友" + onlyGroupNote);
      return;
    }

    candidates.sort(function (a, b) { return (b.days || 0) - (a.days || 0); });
    if (candidates.length > maxFriends) {
      log("共发现 " + candidates.length + " 位火花好友，本次最多处理前 " + maxFriends + " 位");
      candidates = candidates.slice(0, maxFriends);
    }
    log("识别到 " + candidates.length + " 位火花好友：" + candidates.map(function (c) {
      return (c.displayName || c.name) + "(" + c.days + "天)";
    }).join("、"));
    progress(43, "识别到 " + candidates.length + " 位火花好友，准备开始发送…");

    // 4. 依次打开火花会话并发送文案
    var sent = [];
    var failed = [];
    for (var idx = 0; idx < candidates.length; idx++) {
      if (finished) return;
      var c = candidates[idx];
      var dn = c.displayName || c.name;
      log("[" + (idx + 1) + "/" + candidates.length + "] 处理「" + dn + "」");
      progress(45 + Math.floor(idx * 50 / candidates.length), "[" + (idx + 1) + "/" + candidates.length + "] 正在处理「" + dn + "」…");

      var opened = false;
      var item = await findConversationAnywhere(c);
      if (item) {
        clickEl(item);
        await sleep(1200);
        opened = true;
      } else if (!c.blank) {
        opened = await searchAndOpen(c.name);
      }
      if (finished) return;
      if (!opened) {
        log("打开「" + dn + "」失败");
        failed.push(dn + "（打开失败）");
        continue;
      }

      var titleOk = await waitFor(function () {
        return c.blank ? verifyBlankChatTitle() : verifyChatTitle(c.name);
      }, 3500, 300);
      if (finished) return;
      if (!titleOk) {
        log("未确认聊天标题为「" + dn + "」，跳过以避免发错人");
        failed.push(dn + "（标题未确认）");
        continue;
      }
      // 发送前最后一道群聊安全闸：即使扫描阶段漏判，打开后发现是群聊也绝不写入和发送
      var groupOpenEv = isGroupConversationOpen();
      if (groupOpenEv) {
        rememberSkippedGroup(dn);
        log("检测到「" + dn + "」是群聊（" + groupOpenEv + "），已跳过，不发送");
        continue;
      }
      var panelDays = readPanelSparkDays();
      log("已确认「" + dn + "」" + (panelDays > 0 ? "，面板显示火花 " + panelDays + " 天" : ""));

      var editor = await waitFor(function () { return findEditor(); }, 6000, 300);
      if (finished) return;
      if (!editor) {
        log("未找到「" + dn + "」的输入框");
        failed.push(dn + "（无输入框）");
        continue;
      }
      var filled = await fillEditor(editor);
      if (finished) return;
      if (!filled) {
        log("「" + dn + "」输入框写入文案失败");
        failed.push(dn + "（写入失败）");
        continue;
      }
      var ok = await sendMessage(editor);
      if (finished) return;
      if (ok) {
        log("✓ 已向「" + dn + "」发送");
        sent.push(dn);
      } else {
        log("✕ 向「" + dn + "」发送后输入框未清空");
        failed.push(dn + "（发送失败）");
      }
      progress(45 + Math.floor((idx + 1) * 50 / candidates.length),
        "已完成 " + (idx + 1) + "/" + candidates.length + "（成功 " + sent.length + " 位）");
      if (idx < candidates.length - 1) {
        await sleep(1800); // 多个好友之间留出间隔，降低风控概率
      }
    }

    clearTimeout(globalTimer);
    progress(99, "正在整理执行结果…");
    var skippedText = skippedGroupNames.length ? "；已跳过群聊 " + skippedGroupNames.length + " 个" : "";
    if (sent.length > 0) {
      var msg = "已自动续火花 " + sent.length + " 位：" + sent.join("、") + skippedText;
      if (failed.length > 0) msg += "；未完成：" + failed.join("、");
      done("success", msg);
    } else {
      done("error", "未发送成功：" + (failed.length ? failed.join("、") : "没有可发送的好友") + skippedText);
    }
  })().catch(function (e) {
    clearTimeout(globalTimer);
    try { log("脚本异常：" + (e && e.stack ? e.stack : e)); } catch (x) {}
    done("error", "自动化脚本异常：" + (e && e.message ? e.message : e));
  });
})();