import {
  __async,
  __spreadValues
} from "./chunk-WDMUDEB6.js";

// node_modules/keycloak-js/lib/keycloak-dpop.js
var BrowserSignatureAlgs = {
  ES256: "ES256",
  ES384: "ES384",
  ES512: "ES512",
  EdDSA: "EdDSA"
};
var DB_VERSION = 1;
var STORE_NAME = "main";
var STATE_KEY = "dpopState";
var MAX_NONCE_LENGTH = 512;
var VALID_NONCE_PATTERN = /^[\x21-\x7E]+$/;
function isValidNonce(nonce) {
  return typeof nonce === "string" && nonce.length > 0 && nonce.length <= MAX_NONCE_LENGTH && VALID_NONCE_PATTERN.test(nonce);
}
function assertValidNonce(nonce) {
  if (typeof nonce !== "string" || nonce.length === 0) {
    throw new Error("DPoP nonce must be a non-empty string");
  }
  if (nonce.length > MAX_NONCE_LENGTH) {
    throw new Error(`DPoP nonce exceeds maximum length of ${MAX_NONCE_LENGTH} characters`);
  }
  if (!VALID_NONCE_PATTERN.test(nonce)) {
    throw new Error("DPoP nonce contains invalid characters");
  }
}
function hashPrefix(value) {
  return __async(this, null, function* () {
    const data = new TextEncoder().encode(value);
    const hashBuffer = yield crypto.subtle.digest("SHA-256", data);
    return Array.from(new Uint8Array(hashBuffer).slice(0, 8)).map((b) => b.toString(16).padStart(2, "0")).join("");
  });
}
var KEY_GEN_PARAMS = {
  ES256: {
    name: "ECDSA",
    namedCurve: "P-256"
  },
  ES384: {
    name: "ECDSA",
    namedCurve: "P-384"
  },
  ES512: {
    name: "ECDSA",
    namedCurve: "P-521"
  },
  EdDSA: {
    name: "Ed25519"
  }
};
var SIGN_PARAMS = {
  ES256: {
    name: "ECDSA",
    hash: "SHA-256"
  },
  ES384: {
    name: "ECDSA",
    hash: "SHA-384"
  },
  ES512: {
    name: "ECDSA",
    hash: "SHA-512"
  },
  EdDSA: {
    name: "Ed25519"
  }
};
var ECDSA_FALLBACK_ORDER = [BrowserSignatureAlgs.ES256, BrowserSignatureAlgs.ES384, BrowserSignatureAlgs.ES512];
function createDbName(issuer, clientId) {
  return __async(this, null, function* () {
    const [issuerHash, clientHash] = yield Promise.all([hashPrefix(issuer), hashPrefix(clientId)]);
    return `dpop:${issuerHash}:${clientHash}`;
  });
}
var DPoPStoreManager = class {
  /** @type {string} */
  #dbName = "";
  /** @type {IDBDatabase | null} */
  #db = null;
  /** @type {boolean} */
  #useMemoryFallback = false;
  /** @type {DPoPState | undefined} */
  #memoryStore = void 0;
  /** @type {string} */
  #issuer;
  /** @type {string} */
  #clientId;
  /** @type {boolean} */
  #strictStorage;
  /**
   * @param {string} issuer - The authorization server issuer URL
   * @param {string} clientId - The OIDC client identifier
   * @param {boolean} [strictStorage=false] - If true, throws error when IndexedDB is unavailable instead of falling back to memory
   */
  constructor(issuer, clientId, strictStorage = false) {
    this.#issuer = issuer;
    this.#clientId = clientId;
    this.#strictStorage = strictStorage;
  }
  /**
   * Initialize the store manager. Must be called before other operations.
   * @returns {Promise<DPoPStoreManager>}
   */
  init() {
    return __async(this, null, function* () {
      if (this.#db || this.#useMemoryFallback) {
        return this;
      }
      try {
        this.#dbName = yield createDbName(this.#issuer, this.#clientId);
        this.#db = yield this.#openDatabase();
      } catch (error) {
        if (this.#strictStorage) {
          throw new Error("DPoP requires IndexedDB for secure key storage, but it is unavailable.", {
            cause: error
          });
        }
        console.warn("[KEYCLOAK] IndexedDB unavailable, falling back to in-memory storage:", error);
        this.#useMemoryFallback = true;
      }
      return this;
    });
  }
  /**
   * Opens or creates the IndexedDB database.
   * @returns {Promise<IDBDatabase>}
   */
  #openDatabase() {
    return new Promise((resolve, reject) => {
      if (typeof globalThis.indexedDB === "undefined") {
        reject(new Error("IndexedDB is not available"));
        return;
      }
      const request = globalThis.indexedDB.open(this.#dbName, DB_VERSION);
      request.onerror = () => {
        reject(request.error);
      };
      request.onsuccess = () => {
        resolve(request.result);
      };
      request.onupgradeneeded = (event) => {
        const db = (
          /** @type {IDBOpenDBRequest} */
          event.target.result
        );
        const oldVersion = event.oldVersion;
        if (oldVersion < 1) {
          db.createObjectStore(STORE_NAME);
        }
      };
    });
  }
  /**
   * Retrieve the stored key pair and nonce.
   * @returns {Promise<DPoPState | undefined>}
   */
  get() {
    return __async(this, null, function* () {
      if (this.#useMemoryFallback) {
        return this.#memoryStore;
      }
      if (!this.#db) {
        throw new Error("DPoPStoreManager not initialized. Call init() first.");
      }
      return new Promise((resolve, reject) => {
        const transaction = (
          /** @type {IDBDatabase} */
          this.#db.transaction(STORE_NAME, "readonly")
        );
        const store = transaction.objectStore(STORE_NAME);
        const request = store.get(STATE_KEY);
        request.onerror = () => {
          reject(request.error);
        };
        request.onsuccess = () => {
          resolve(request.result);
        };
      });
    });
  }
  /**
   * Store or overwrite the key pair and optional nonce.
   * @param {DPoPState} state - The state to store
   * @returns {Promise<void>}
   */
  set(state) {
    return __async(this, null, function* () {
      if (this.#useMemoryFallback) {
        this.#memoryStore = state;
        return;
      }
      if (!this.#db) {
        throw new Error("DPoPStoreManager not initialized. Call init() first.");
      }
      return new Promise((resolve, reject) => {
        const transaction = (
          /** @type {IDBDatabase} */
          this.#db.transaction(STORE_NAME, "readwrite")
        );
        const store = transaction.objectStore(STORE_NAME);
        const request = store.put(state, STATE_KEY);
        request.onerror = () => {
          reject(request.error);
        };
        request.onsuccess = () => {
          resolve();
        };
      });
    });
  }
  /**
   * Delete all stored data. Called on logout.
   * @returns {Promise<void>}
   */
  flush() {
    return __async(this, null, function* () {
      if (this.#useMemoryFallback) {
        this.#memoryStore = void 0;
        return;
      }
      if (!this.#db) {
        throw new Error("DPoPStoreManager not initialized. Call init() first.");
      }
      return new Promise((resolve, reject) => {
        const transaction = (
          /** @type {IDBDatabase} */
          this.#db.transaction(STORE_NAME, "readwrite")
        );
        const store = transaction.objectStore(STORE_NAME);
        const request = store.delete(STATE_KEY);
        request.onerror = () => {
          reject(request.error);
        };
        request.onsuccess = () => {
          resolve();
        };
      });
    });
  }
  /**
   * Update only the nonce while preserving existing keys.
   * Convenience method for handling DPoP-Nonce header responses.
   * @param {string} nonce - The new nonce from the authorization server
   * @returns {Promise<void>}
   * @throws {Error} If nonce fails validation
   */
  updateNonce(nonce) {
    return __async(this, null, function* () {
      assertValidNonce(nonce);
      const state = yield this.get();
      if (state) {
        state.nonce = nonce;
        yield this.set(state);
      }
    });
  }
  /**
   * Close the database connection.
   */
  close() {
    if (this.#db) {
      this.#db.close();
      this.#db = null;
    }
  }
};
var DPoPSignatureProvider = class {
  /** @type {BrowserSignatureAlgs} */
  #alg;
  /** @type {DPoPStoreManager} */
  #store;
  /** @type {string[]} */
  #serverAllowedAlgorithms;
  /** @type {Map<string, string>} Resource server nonces keyed by origin */
  #resourceNonces = /* @__PURE__ */ new Map();
  /** @type {(() => number)|undefined} */
  #getTimeSkew;
  /**
   * @param {DPoPSignatureProviderOptions} options
   */
  constructor(options) {
    const {
      issuerUrl,
      clientId,
      serverSupportedAlgorithms,
      requestedAlgorithm,
      strictStorage = false,
      getTimeSkew
    } = options;
    this.#getTimeSkew = getTimeSkew;
    if (typeof crypto === "undefined" || !crypto.subtle) {
      throw new Error("DPoP requires Web Crypto API (crypto.subtle) which is not available in this environment.");
    }
    if (!issuerUrl) {
      throw new Error("DPoP requires issuerUrl");
    }
    if (!clientId) {
      throw new Error("DPoP requires clientId");
    }
    if (!serverSupportedAlgorithms || !Array.isArray(serverSupportedAlgorithms)) {
      throw new Error("DPoP requires serverSupportedAlgorithms array");
    }
    this.#serverAllowedAlgorithms = serverSupportedAlgorithms;
    let chosenAlgorithm = BrowserSignatureAlgs.ES256;
    if (requestedAlgorithm !== void 0) {
      if (!this.#serverAllowedAlgorithms.includes(requestedAlgorithm)) {
        throw new Error(`Requested algorithm '${requestedAlgorithm}' is not supported by the server. Server supports: ${this.#serverAllowedAlgorithms.join(", ")}`);
      }
      chosenAlgorithm = requestedAlgorithm;
    }
    this.#alg = chosenAlgorithm;
    this.#store = new DPoPStoreManager(issuerUrl.toString(), clientId, strictStorage);
  }
  init() {
    return __async(this, null, function* () {
      yield this.#store.init();
      let state = yield this.#store.get();
      if (state) {
        const expectedParams = (
          /** @type {EcKeyGenParams & Algorithm} */
          KEY_GEN_PARAMS[this.#alg]
        );
        const storedAlg = (
          /** @type {EcKeyAlgorithm} */
          state.keys.publicKey.algorithm
        );
        if (storedAlg.name !== expectedParams.name || expectedParams.namedCurve && storedAlg.namedCurve !== expectedParams.namedCurve) {
          console.warn("[KEYCLOAK] Stored DPoP key algorithm does not match requested algorithm, regenerating key pair.");
          yield this.#store.flush();
          state = void 0;
        }
      }
      if (!state) {
        const keys = yield this.#generateKeyPair();
        state = {
          keys
        };
        yield this.#store.set(state);
      }
    });
  }
  /**
   * @returns {Promise<CryptoKeyPair>}
   */
  #generateKeyPair() {
    return __async(this, null, function* () {
      const params = KEY_GEN_PARAMS[this.#alg];
      if (!params) {
        throw new Error(`Unknown signature algorithm: ${this.#alg}`);
      }
      try {
        return (
          /** @type {CryptoKeyPair} */
          yield crypto.subtle.generateKey(params, false, ["sign"])
        );
      } catch (ex) {
        if (!(ex instanceof DOMException && ex.name === "NotSupportedError")) {
          throw ex;
        }
        if (this.#alg !== BrowserSignatureAlgs.EdDSA) {
          throw ex;
        }
        const fallback = ECDSA_FALLBACK_ORDER.find((alg) => this.#serverAllowedAlgorithms.includes(alg));
        if (!fallback) {
          throw new Error("No supported algorithm available in this browser");
        }
        this.#alg = fallback;
        return this.#generateKeyPair();
      }
    });
  }
  /**
   * @param {Uint8Array<ArrayBuffer>} msg
   * @param {CryptoKey} key
   * @returns {Promise<ArrayBuffer>}
   */
  #sign(msg, key) {
    return __async(this, null, function* () {
      const params = SIGN_PARAMS[this.#alg];
      if (!params) {
        throw new Error(`Unknown signature algorithm: ${this.#alg}`);
      }
      return yield crypto.subtle.sign(params, key, msg);
    });
  }
  /**
   * Clear all stored DPoP state (keys and nonce) for this client. Called on logout.
   * Only affects the keys for this specific issuer+clientId combination.
   * @returns {Promise<void>}
   */
  flush() {
    return __async(this, null, function* () {
      yield this.#store.flush();
    });
  }
  /**
   * Get the stored authorization server nonce.
   * @returns {Promise<string | undefined>}
   */
  getAuthServerNonce() {
    return __async(this, null, function* () {
      const state = yield this.#store.get();
      return state?.nonce;
    });
  }
  /**
   * Update the authorization server nonce. Called after receiving DPoP-Nonce header.
   * @param {string} nonce
   * @returns {Promise<void>}
   */
  updateAuthServerNonce(nonce) {
    return __async(this, null, function* () {
      yield this.#store.updateNonce(nonce);
    });
  }
  /**
   * Get the stored resource server nonce for a given origin.
   * @param {string} origin - The resource server origin (e.g., "https://api.example.com")
   * @returns {string | undefined} The stored nonce, or undefined if none exists
   */
  getResourceServerNonce(origin) {
    return this.#resourceNonces.get(origin);
  }
  /**
   * Update the resource server nonce for a given origin. Called after receiving DPoP-Nonce header.
   * Silently ignores invalid nonces to prevent DoS attacks.
   * @param {string} origin - The resource server origin
   * @param {string} nonce - The nonce from the DPoP-Nonce response header
   */
  updateResourceServerNonce(origin, nonce) {
    if (!isValidNonce(nonce)) {
      return;
    }
    this.#resourceNonces.set(origin, nonce);
  }
  /**
   * @param {string} url
   * @param {string} httpMethod
   * @param {string} [accessToken] Access token if calling resource server
   * @param {string} [nonce] Server-provided nonce
   * @returns {Promise<string>}
   */
  generateDPoPProof(url, httpMethod, accessToken, nonce) {
    return __async(this, null, function* () {
      const payload = __spreadValues(__spreadValues({
        jti: crypto.randomUUID(),
        htm: httpMethod,
        htu: (() => {
          const urlObj = new URL(url);
          return urlObj.origin + urlObj.pathname;
        })(),
        iat: Math.floor(Date.now() / 1e3) - (this.#getTimeSkew?.() ?? 0)
      }, accessToken !== void 0 && {
        ath: base64UrlEncodeBuffer(yield sha256Digest(accessToken))
      }), nonce !== void 0 && {
        nonce
      });
      const state = yield this.#store.get();
      if (state === void 0) throw new Error("DPoP not initialized");
      const exportedJwk = yield crypto.subtle.exportKey("jwk", state.keys.publicKey);
      const header = {
        alg: this.#alg,
        typ: "dpop+jwt",
        // Note: `y` is undefined for EdDSA/OKP keys (RFC 8037) but present for EC keys.
        // JSON.stringify omits undefined values, so this produces valid JWKs for both.
        jwk: {
          crv: exportedJwk.crv,
          kty: exportedJwk.kty,
          x: exportedJwk.x,
          y: exportedJwk.y
        }
      };
      const te = new TextEncoder();
      const unsignedToken = `${base64UrlEncodeBuffer(te.encode(JSON.stringify(header)))}.${base64UrlEncodeBuffer(te.encode(JSON.stringify(payload)))}`;
      const signature = yield this.#sign(te.encode(unsignedToken), state.keys.privateKey);
      return `${unsignedToken}.${base64UrlEncodeBuffer(signature)}`;
    });
  }
};
function sha256Digest(message) {
  return __async(this, null, function* () {
    const encoder = new TextEncoder();
    const data = encoder.encode(message);
    if (typeof crypto === "undefined" || typeof crypto.subtle === "undefined") {
      throw new Error("Web Crypto API is not available.");
    }
    return yield crypto.subtle.digest("SHA-256", data);
  });
}
function base64UrlEncodeBuffer(buffer) {
  const bytes = buffer instanceof Uint8Array ? buffer : new Uint8Array(buffer);
  const binary = String.fromCharCode(...bytes);
  return btoa(binary).replaceAll("+", "-").replaceAll("/", "_").replaceAll("=", "");
}
export {
  BrowserSignatureAlgs,
  DPoPSignatureProvider
};
//# sourceMappingURL=keycloak-dpop-OHK5EZZ6.js.map
