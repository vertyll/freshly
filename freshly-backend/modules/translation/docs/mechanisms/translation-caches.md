# Translation caches

How serving a bundle stays fast.

`CachedTranslationBundles` caches whole bundles and sits on page load — without it a
conditional request would still load every key and hash them just to discover the client
already had them, and the 304 would cost more than the response it avoids.

It evicts wholesale on any edit. Computing which bundles a changed key affects is more code
than refilling, and a stale entry means an administrator's correction does not appear.

It is in memory, so it is single-instance-correct only. A shared cache is a change to
the platform's `CacheConfig` alone.

The other decisions — no fallback to another language, outdated overrides, the public address, one context per key,
a refused default that stops the start, no tenancy — and the spreadsheet import and export are in
[Translations](../../../../docs/mechanisms/translation-catalog.md).
