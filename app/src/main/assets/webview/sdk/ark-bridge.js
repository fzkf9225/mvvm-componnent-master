/**
 * ArkBridge — H5 侧 JSBridge 示例 SDK（无构建 / 可复制）。
 *
 * 三通道：
 *   call  — 同步或单次异步（Promise，一次终态）
 *   watch — keepCallback 流（同一 callbackId 多次 onResult）
 *   on    — Native notifyEvent 广播（无发起方，如 authExpired）
 *
 * 依赖 Native：window[bridgeName].execute / ping，以及 window.__arkBridge.onResult / onEvent。
 * 协议成功码：response.code === '200'；流式字段：response.keepCallback === true。
 *
 * 示例 SDK，后续可独立发包；请勿当作已发布 npm 包。
 */
(function (global) {
  'use strict';

  var DEFAULT_BRIDGE_NAME = 'ArkWebView';
  var DEFAULT_TIMEOUT_MS = 60000;
  var SUCCESS_CODE = '200';

  var cfg = {
    bridgeName: DEFAULT_BRIDGE_NAME,
    timeoutMs: DEFAULT_TIMEOUT_MS
  };

  /** @type {Object.<string, {onData:Function, onDone:?Function, onError:?Function, timer:?number}>} */
  var watchers = {};
  /** @type {Object.<string, {resolve:Function, reject:Function, timer:?number}>} */
  var callWaiters = {};
  /** @type {Object.<string, Function[]>} */
  var eventHandlers = {};

  var prevOnResult = null;
  var prevOnEvent = null;
  var hookInstalled = false;
  var idSeq = 0;

  function nowId(prefix) {
    idSeq += 1;
    return (prefix || 'cb') + '-' + Date.now() + '-' + idSeq;
  }

  function getNative() {
    var name = cfg.bridgeName || DEFAULT_BRIDGE_NAME;
    return global[name];
  }

  function isAvailable() {
    var n = getNative();
    return !!(n && typeof n.execute === 'function');
  }

  function parse(raw) {
    if (raw == null) {
      return { code: '30099', message: 'empty response', data: null };
    }
    if (typeof raw === 'object') {
      return raw;
    }
    try {
      return JSON.parse(String(raw));
    } catch (e) {
      return { code: '30099', message: String(raw), data: null };
    }
  }

  function isOk(res) {
    return !!(res && String(res.code) === SUCCESS_CODE);
  }

  function isPending(res) {
    return !!(res && res.data && res.data.pending === true);
  }

  function isKeep(res) {
    return !!(res && (res.keepCallback === true || res.keepCallback === 'true'));
  }

  function argsToJson(args) {
    if (args == null) {
      return '{}';
    }
    if (typeof args === 'string') {
      return args;
    }
    try {
      return JSON.stringify(args);
    } catch (e) {
      return '{}';
    }
  }

  function clearTimer(entry) {
    if (entry && entry.timer != null) {
      clearTimeout(entry.timer);
      entry.timer = null;
    }
  }

  function installHook() {
    if (hookInstalled) {
      return;
    }
    hookInstalled = true;
    global.__arkBridge = global.__arkBridge || {};
    prevOnResult = typeof global.__arkBridge.onResult === 'function'
      ? global.__arkBridge.onResult
      : null;
    prevOnEvent = typeof global.__arkBridge.onEvent === 'function'
      ? global.__arkBridge.onEvent
      : null;

    global.__arkBridge.onResult = function (callbackId, response) {
      var res = parse(response);
      dispatchResult(callbackId, res);
      if (typeof prevOnResult === 'function') {
        try {
          prevOnResult(callbackId, res);
        } catch (e) { /* ignore */ }
      }
    };

    global.__arkBridge.onEvent = function (event, data) {
      dispatchEvent(event, data);
      if (typeof prevOnEvent === 'function') {
        try {
          prevOnEvent(event, data);
        } catch (e) { /* ignore */ }
      }
    };
  }

  function dispatchResult(callbackId, res) {
    var watcher = watchers[callbackId];
    if (watcher) {
      clearTimer(watcher);
      if (isKeep(res)) {
        if (typeof watcher.onData === 'function') {
          try {
            watcher.onData(res);
          } catch (e) { /* ignore */ }
        }
        return;
      }
      delete watchers[callbackId];
      if (isOk(res)) {
        if (typeof watcher.onData === 'function') {
          try {
            watcher.onData(res);
          } catch (e1) { /* ignore */ }
        }
        if (typeof watcher.onDone === 'function') {
          try {
            watcher.onDone(res);
          } catch (e2) { /* ignore */ }
        }
      } else if (typeof watcher.onError === 'function') {
        try {
          watcher.onError(res);
        } catch (e3) { /* ignore */ }
      } else if (typeof watcher.onDone === 'function') {
        try {
          watcher.onDone(res);
        } catch (e4) { /* ignore */ }
      }
      return;
    }

    var waiter = callWaiters[callbackId];
    if (waiter) {
      clearTimer(waiter);
      delete callWaiters[callbackId];
      if (isOk(res)) {
        waiter.resolve(res);
      } else {
        waiter.reject(res);
      }
    }
  }

  function dispatchEvent(event, data) {
    var list = eventHandlers[event];
    if (!list || !list.length) {
      return;
    }
    var copy = list.slice();
    for (var i = 0; i < copy.length; i++) {
      try {
        copy[i](data, event);
      } catch (e) { /* ignore */ }
    }
  }

  function config(options) {
    if (!options) {
      return;
    }
    if (options.bridgeName) {
      cfg.bridgeName = String(options.bridgeName);
    }
    if (options.timeoutMs != null && !isNaN(Number(options.timeoutMs))) {
      cfg.timeoutMs = Number(options.timeoutMs);
    }
  }

  function ready(timeoutMs) {
    installHook();
    var wait = timeoutMs != null ? Number(timeoutMs) : 3000;
    return new Promise(function (resolve, reject) {
      if (isAvailable()) {
        resolve(true);
        return;
      }
      var start = Date.now();
      var timer = setInterval(function () {
        if (isAvailable()) {
          clearInterval(timer);
          resolve(true);
          return;
        }
        if (Date.now() - start >= wait) {
          clearInterval(timer);
          reject({ code: '30099', message: 'bridge not available' });
        }
      }, 50);
    });
  }

  function ping() {
    installHook();
    var n = getNative();
    if (!n || typeof n.ping !== 'function') {
      return Promise.reject({ code: '30099', message: 'ping unavailable' });
    }
    return Promise.resolve(parse(n.ping()));
  }

  /**
   * 同步调试入口；异步 API 请用 call / watch。
   */
  function execSync(service, action, args) {
    installHook();
    var n = getNative();
    if (!n || typeof n.execute !== 'function') {
      return { code: '30099', message: 'bridge not available' };
    }
    return parse(n.execute(service, action, '', argsToJson(args)));
  }

  /**
   * 单次调用（Promise）。勿用于 keepCallback 流。
   */
  function call(service, action, args) {
    installHook();
    return new Promise(function (resolve, reject) {
      var n = getNative();
      if (!n || typeof n.execute !== 'function') {
        reject({ code: '30099', message: 'bridge not available' });
        return;
      }
      var callbackId = nowId('call');
      var raw = n.execute(service, action, callbackId, argsToJson(args));
      var res = parse(raw);
      if (!isPending(res) && !isKeep(res)) {
        if (isOk(res)) {
          resolve(res);
        } else {
          reject(res);
        }
        return;
      }
      var entry = {
        resolve: resolve,
        reject: reject,
        timer: null
      };
      entry.timer = setTimeout(function () {
        if (callWaiters[callbackId]) {
          delete callWaiters[callbackId];
          reject({ code: '30099', message: 'call timeout', callbackId: callbackId });
        }
      }, cfg.timeoutMs);
      callWaiters[callbackId] = entry;
    });
  }

  /**
   * keepCallback 流。
   * @returns {{ callbackId: string, cancel: Function }}
   */
  function watch(service, action, args, onData, options) {
    installHook();
    options = options || {};
    var n = getNative();
    if (!n || typeof n.execute !== 'function') {
      throw new Error('bridge not available');
    }
    if (typeof onData !== 'function') {
      throw new Error('onData required');
    }
    var callbackId = nowId('watch');
    var clearService = options.clearService || service;
    var clearAction = options.clearAction || null;
    var clearArgs = options.clearArgs || function (id) {
      return { callbackId: id };
    };

    var entry = {
      onData: onData,
      onDone: typeof options.onDone === 'function' ? options.onDone : null,
      onError: typeof options.onError === 'function' ? options.onError : null,
      timer: null
    };
    watchers[callbackId] = entry;

    var raw = n.execute(service, action, callbackId, argsToJson(args));
    var res = parse(raw);
    if (!isOk(res) && !isPending(res)) {
      delete watchers[callbackId];
      if (entry.onError) {
        entry.onError(res);
      }
    }

    return {
      callbackId: callbackId,
      cancel: function () {
        if (!watchers[callbackId] && !callWaiters[callbackId]) {
          /* already ended */
        }
        delete watchers[callbackId];
        if (clearAction) {
          try {
            n.execute(clearService, clearAction, '', argsToJson(clearArgs(callbackId)));
          } catch (e) { /* ignore */ }
        }
      }
    };
  }

  function on(event, handler) {
    installHook();
    if (!event || typeof handler !== 'function') {
      return function () {};
    }
    if (!eventHandlers[event]) {
      eventHandlers[event] = [];
    }
    eventHandlers[event].push(handler);
    return function () {
      off(event, handler);
    };
  }

  function off(event, handler) {
    var list = eventHandlers[event];
    if (!list) {
      return;
    }
    if (!handler) {
      delete eventHandlers[event];
      return;
    }
    for (var i = list.length - 1; i >= 0; i--) {
      if (list[i] === handler) {
        list.splice(i, 1);
      }
    }
  }

  function once(event, handler) {
    var wrap = function (data, ev) {
      off(event, wrap);
      handler(data, ev);
    };
    return on(event, wrap);
  }

  /**
   * H5 侧业务门面：ArkBridge.register('order', { getDetail: fn | 'getDetail' })
   */
  function register(name, apiMap) {
    if (!name || !apiMap) {
      return;
    }
    var ns = {};
    Object.keys(apiMap).forEach(function (key) {
      var val = apiMap[key];
      if (typeof val === 'function') {
        ns[key] = val.bind(ns);
      } else if (typeof val === 'string') {
        ns[key] = function (args) {
          return call(name, val, args);
        };
      }
    });
    ArkBridge[name] = ns;
  }

  function facadeCall(service, action) {
    return function (args) {
      return call(service, action, args || {});
    };
  }

  var ArkBridge = {
    config: config,
    isAvailable: isAvailable,
    ready: ready,
    ping: ping,
    parse: parse,
    isOk: isOk,
    execSync: execSync,
    call: call,
    watch: watch,
    on: on,
    off: off,
    once: once,
    register: register,
    SUCCESS: SUCCESS_CODE,
    app: {
      getInfo: facadeCall('App', 'getInfo')
    },
    device: {
      getInfo: facadeCall('Device', 'getInfo'),
      getSafeArea: facadeCall('Device', 'getSafeArea'),
      vibrate: facadeCall('Device', 'vibrate')
    },
    network: {
      getInfo: facadeCall('Network', 'getInfo')
    },
    env: {
      getInfo: facadeCall('Env', 'getInfo')
    },
    user: {
      getInfo: facadeCall('User', 'getInfo'),
      isLogin: facadeCall('User', 'isLogin'),
      getToken: facadeCall('User', 'getToken'),
      getRefreshToken: facadeCall('User', 'getRefreshToken'),
      goLogin: facadeCall('User', 'goLogin'),
      requestLogin: facadeCall('User', 'requestLogin')
    },
    ui: {
      toast: facadeCall('UI', 'toast'),
      setTitle: facadeCall('UI', 'setTitle'),
      /** 批量改 Toolbar；颜色用 #RRGGBB；不支持改返回图标 drawable */
      setToolbar: facadeCall('UI', 'setToolbar'),
      close: facadeCall('UI', 'close'),
      copyText: facadeCall('UI', 'copyText'),
      openExternal: facadeCall('UI', 'openExternal'),
      openAppSettings: facadeCall('UI', 'openAppSettings'),
      share: facadeCall('UI', 'share')
    },
    scan: {
      start: facadeCall('Scan', 'start')
    },
    location: {
      getOnce: facadeCall('Location', 'getOnce'),
      /**
       * @param {object|function} argsOrOnData
       * @param {function=} onData
       */
      watch: function (argsOrOnData, onData) {
        var args = {};
        var cb = onData;
        if (typeof argsOrOnData === 'function') {
          cb = argsOrOnData;
        } else {
          args = argsOrOnData || {};
          cb = onData;
        }
        return watch('Location', 'watch', args, cb, {
          clearAction: 'clearWatch',
          clearArgs: function (id) {
            return { callbackId: id };
          }
        });
      },
      clearWatch: function (callbackId) {
        return call('Location', 'clearWatch', { callbackId: callbackId || '' });
      }
    },
    /**
     * MMKV 轻量存储（key 自动加 h5. 前缀；secure 走加密库）。
     * 勿用此通道存 App token，请用 user.getToken。
     */
    storage: {
      set: facadeCall('Storage', 'set'),
      get: facadeCall('Storage', 'get'),
      remove: facadeCall('Storage', 'remove'),
      contains: facadeCall('Storage', 'contains'),
      /** 仅清 h5.*；传 { secure:true } 清加密库前缀键，不会 clearAll 整库 */
      clear: facadeCall('Storage', 'clear')
    }
  };

  installHook();
  global.ArkBridge = ArkBridge;
})(typeof window !== 'undefined' ? window : this);
