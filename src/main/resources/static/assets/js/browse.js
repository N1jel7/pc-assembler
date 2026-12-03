(() => {
  'use strict';
  function initialize() {
    const form = document.querySelector('[data-search-form]');
    let region = document.querySelector('[data-search-results]');
    if (!form || !region) return;
    const query = form.querySelector('[data-live-search]');
    const clear = form.querySelector('[data-clear-query]');
    const errorBox = form.querySelector('[data-search-error]');
    let timer;
    let controller;
    let generation = 0;
    let composing = false;
    const path = new URL(form.action, location.href).pathname;

    function cancelPending() {
      ++generation;
      controller?.abort();
      form.classList.remove('is-loading');
      region.removeAttribute('aria-busy');
    }

    function syncFields(doc) {
      const source = doc.getElementById(form.id);
      if (!source) return;
      for (const control of form.elements) {
        if (!control.name || control.type === 'submit' || control.name === '_csrf') continue;
        const fresh = [...source.elements].find(el => el.name === control.name);
        if (fresh && !control.disabled) control.value = fresh.value;
      }
      clear.hidden = !query.value;
    }

    function decorate() {
      clear.hidden = !query.value;
      region.querySelectorAll('[data-filter-key]').forEach(chip => {
        const key = chip.dataset.filterKey;
        if (!['producer','componentType','country','valueType','role','inStock','status','visibility'].includes(key)) return;
        const control = [...form.elements].find(el => el.name === key && el.tagName === 'SELECT');
        if (control?.value) chip.querySelector('[data-chip-label]').textContent = control.selectedOptions[0].textContent;
      });
      const tokens = query.value.trim().split(/\s+/).filter(Boolean).slice(0, 10);
      if (!tokens.length) return;
      const expression = new RegExp(tokens.map(word => word.replace(/[.*+?^${}()|[\]\\]/g, '\\$&')).join('|'), 'gi');
      region.querySelectorAll('[data-search-title]').forEach(title => {
        const text = title.textContent;
        const fragment = document.createDocumentFragment();
        let last = 0;
        for (const match of text.matchAll(expression)) {
          fragment.append(document.createTextNode(text.slice(last, match.index)));
          const mark = document.createElement('mark'); mark.textContent = match[0]; fragment.append(mark);
          last = match.index + match[0].length;
        }
        fragment.append(document.createTextNode(text.slice(last)));
        title.replaceChildren(fragment);
      });
    }

    function formUrl() {
      const url = new URL(form.action, location.href);
      const data = new FormData(form);
      data.forEach((value, key) => { if (typeof value === 'string' && value.trim()) url.searchParams.set(key, value.trim()); });
      url.searchParams.delete('page');
      return url;
    }

    function validPrices() {
      const from = form.elements.namedItem('priceFrom');
      const to = form.elements.namedItem('priceTo');
      if (from && to) {
        to.setCustomValidity('');
        if (from.value !== '' && to.value !== '' && Number(from.value) > Number(to.value))
          to.setCustomValidity('Цена «до» должна быть не меньше цены «от».');
      }
      return form.reportValidity();
    }

    async function load(url, mode = 'replace', scroll = false) {
      url = new URL(url, location.href);
      if (url.origin !== location.origin || url.pathname !== path) return;
      clearTimeout(timer);
      const ticket = ++generation;
      controller?.abort();
      controller = new AbortController();
      errorBox.hidden = true;
      form.classList.add('is-loading');
      region.setAttribute('aria-busy', 'true');
      try {
        const response = await fetch(url, {signal: controller.signal, credentials: 'same-origin', headers: {'Accept': 'text/html'}});
        if (!response.ok || response.redirected) throw new Error('Не удалось обновить результаты. Если сессия завершена, войди заново.');
        const doc = new DOMParser().parseFromString(await response.text(), 'text/html');
        const next = doc.querySelector('[data-search-results]');
        if (!next) throw new Error('Не удалось загрузить результаты. Попробуй ещё раз.');
        if (ticket !== generation) return;
        region.replaceWith(next); region = next;
        syncFields(doc);
        if (mode === 'push') history.pushState(null, '', url.pathname + url.search);
        else if (mode === 'replace') history.replaceState(null, '', url.pathname + url.search);
        decorate();
        if (scroll) region.scrollIntoView({block: 'start', behavior: matchMedia('(prefers-reduced-motion: reduce)').matches ? 'instant' : 'smooth'});
      } catch (error) {
        if (error.name !== 'AbortError' && ticket === generation) {
          errorBox.textContent = error.message || 'Не удалось связаться с сервером. Повтори поиск.';
          errorBox.hidden = false;
        }
      } finally {
        if (ticket === generation) { form.classList.remove('is-loading'); region.removeAttribute('aria-busy'); }
      }
    }

    form.addEventListener('submit', event => { event.preventDefault(); if (validPrices()) load(formUrl(), 'push'); });
    query.addEventListener('input', () => {
      cancelPending();
      clear.hidden = !query.value;
      clearTimeout(timer);
      if (!composing) timer = setTimeout(() => { if (validPrices()) load(formUrl()); }, 450);
    });
    query.addEventListener('compositionstart', () => { composing = true; clearTimeout(timer); cancelPending(); });
    query.addEventListener('compositionend', () => { composing = false; timer = setTimeout(() => load(formUrl()), 450); });
    clear.addEventListener('click', () => { query.value = ''; query.focus(); clear.hidden = true; if (validPrices()) load(formUrl(), 'push'); });
    document.addEventListener('change', event => { if (event.target.form === form && event.target !== query) { cancelPending(); if (validPrices()) load(formUrl(), 'push'); } });
    document.addEventListener('click', event => {
      const link = event.target.closest('[data-search-link]');
      if (!link || event.defaultPrevented || event.button !== 0 || event.ctrlKey || event.metaKey || event.shiftKey || event.altKey) return;
      const url = new URL(link.href, location.href);
      if (url.origin !== location.origin || url.pathname !== path) return;
      event.preventDefault();
      load(url, 'push', Boolean(link.closest('.browse-pagination')));
    });
    window.addEventListener('popstate', () => load(location.href, 'none'));
    document.addEventListener('keydown', event => {
      const active = document.activeElement;
      if (event.key === '/' && !event.ctrlKey && !event.metaKey && !['INPUT','TEXTAREA','SELECT'].includes(active.tagName) && !active.isContentEditable) { event.preventDefault(); query.focus(); }
      if (event.key === 'Escape' && active === query && query.value) { query.value = ''; clear.hidden = true; load(formUrl(), 'push'); }
    });
    decorate();
  }
  if (document.readyState === 'loading') document.addEventListener('DOMContentLoaded', initialize); else initialize();
})();
