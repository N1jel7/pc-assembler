(() => {
  'use strict';
  const root = document.querySelector('[data-configurator]');
  if (!root) return;
  const $ = (selector) => root.querySelector(selector);
  const nameInput = $('#build-name');
  const picker = $('[data-picker]');
  const completion = $('[data-completion]');
  const csrf = document.querySelector('meta[name="_csrf"]').content;
  const csrfHeader = document.querySelector('meta[name="_csrf_header"]').content;
  const api = '/api/v1/configurator';
  const escape = (value) => String(value ?? '').replace(/[&<>"']/g, c => ({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c]));
  const money = (value) => Number(value || 0).toLocaleString('ru-RU', {minimumFractionDigits: 2, maximumFractionDigits: 2});
  let buildId = root.dataset.buildId || null;
  let workspace = null;
  const draftKey = crypto.randomUUID();
  let savedName = nameInput.value;
  let tail = Promise.resolve();
  let pending = 0;
  let retry = null;
  let nameTimer;
  let toastTimer;
  let pickerType;
  let pickerPage = 1;
  let pickerPages = 1;
  let searchTimer;
  let searchRequest = 0;
  let requestController;
  let loading = Boolean(buildId);
  const quantityChanges = new Map();
  let quantityTimer;

  async function request(url, method = 'GET', body) {
    const options = {method, credentials: 'same-origin', headers: {'Accept': 'application/json'}};
    if (method !== 'GET') options.headers[csrfHeader] = csrf;
    if (body instanceof FormData) options.body = body;
    else if (body !== undefined) {
      options.headers['Content-Type'] = 'application/json';
      options.body = JSON.stringify(body);
    }
    const response = await fetch(url, options);
    let data = null;
    if (response.headers.get('Content-Type')?.includes('application/json')) data = await response.json();
    if (!response.ok) {
      if (response.status === 401) throw new Error('Сессия завершена. Войди в аккаунт заново.');
      if (response.status === 403) throw new Error('Нет доступа. Обнови страницу или войди заново.');
      throw new Error(data?.description || data?.message || 'Не удалось сохранить изменения. Попробуй ещё раз.');
    }
    if (!data) throw new Error('Сервер не вернул данные. Обнови страницу.');
    return data;
  }

  function toast(message) {
    const box = $('[data-toast]');
    box.textContent = message;
    box.hidden = false;
    clearTimeout(toastTimer);
    toastTimer = setTimeout(() => { box.hidden = true; }, 7000);
  }

  function saveState(text, error = false) {
    $('[data-save-status]').textContent = text;
    const box = $('.cfg-save');
    box.classList.toggle('is-error', error);
    box.classList.toggle('is-saving', pending > 0);
    $('[data-retry]').hidden = !retry;
    root.querySelectorAll('[data-mutation], [data-finish], [data-confirm-finish]').forEach(button => {
      button.disabled = pending > 0 || loading;
    });
    $('#build-photos').disabled = !buildId || pending > 0 || loading;
  }

  function enqueue(task) {
    pending++;
    saveState('Сохраняем изменения…');
    const job = tail.then(async () => {
      try {
        const data = await task();
        if (data) render(data);
        retry = null;
        return data;
      } catch (error) {
        retry = () => enqueue(task);
        toast(error.message || 'Не удалось связаться с сервером. Проверь подключение.');
        throw error;
      } finally {
        pending--;
        saveState(retry ? 'Изменения не сохранены' : (nameInput.value !== savedName ? 'Есть несохранённое название' : 'Изменения сохранены'), Boolean(retry));
      }
    });
    tail = job.catch(() => {});
    return job;
  }

  function visibleIssues(data) {
    return (data?.compatibility.issues || []).filter(issue => issue.severity !== 'INCOMPLETE' && issue.rule !== 'completeness');
  }

  function render(data) {
    workspace = data;
    const build = data.build;
    if (!buildId) {
      buildId = String(build.buildId);
      root.dataset.buildId = buildId;
      history.replaceState(null, '', `/builds/${buildId}/edit`);
    }
    savedName = build.name;
    if ((nameInput.value.trim() || 'Моя сборка') === build.name) nameInput.value = build.name;
    $('[data-total]').textContent = money(build.price);
    $('[data-progress-label]').textContent = `${data.selectedRequired} из ${data.totalRequired}`;
    $('[data-progress]').max = data.totalRequired;
    $('[data-progress]').value = data.selectedRequired;
    $('[data-progress-hint]').textContent = data.missing.length
      ? 'Добавляй детали в любом порядке. Необязательные не влияют на прогресс.'
      : 'Все обязательные компоненты на месте.';
    $('[data-build-status]').textContent = build.status === 'READY' ? 'Готова' : 'Черновик';
    $('[data-draft-note]').textContent = build.status === 'READY'
      ? (build.visibility === 'PUBLIC' ? 'Сборка опубликована. Ссылку можно отправить друзьям.' : 'Готовая сборка сохранена в личном кабинете.')
      : 'Черновик сохраняется автоматически. Вернуться к нему можно в кабинете.';
    const link = $('[data-detail-link]');
    link.hidden = false;
    link.href = `/builds/${buildId}`;
    const issues = visibleIssues(data);
    const errors = issues.filter(issue => issue.severity === 'ERROR');
    const warnings = issues.filter(issue => issue.severity === 'WARNING' && issue.rule !== 'missing-data');
    const unknown = issues.filter(issue => issue.rule === 'missing-data');
    const health = $('[data-health]');
    health.classList.toggle('is-error', errors.length > 0);
    health.classList.toggle('is-warning', !errors.length && warnings.length > 0);
    $('[data-health-title]').textContent = errors.length ? 'Есть несовместимые детали'
      : warnings.length ? 'Есть несколько нюансов' : unknown.length ? 'Не все параметры известны' : build.partitions.length > 1 ? 'Пока без конфликтов' : 'Хорошее начало';
    $('[data-health-text]').textContent = errors.length ? 'Замени отмеченные компоненты, чтобы они подошли друг к другу.'
      : 'Проверяем выбранные детали по мере добавления.';
    $('[data-summary-issues]').innerHTML = issues.slice(0, 3).map(issue =>
      `<li class="is-${issue.rule === 'missing-data' ? 'neutral' : issue.severity === 'ERROR' ? 'error' : 'warning'}">${escape(issue.message)}</li>`).join('');

    root.querySelectorAll('.cfg-row').forEach(row => {
      const part = build.partitions.find(p => String(p.componentTypeId) === row.dataset.typeId);
      row.classList.toggle('is-selected', Boolean(part));
      const related = part ? errors.filter(issue => issue.componentIds.includes(part.componentId)) : [];
      row.classList.toggle('slot-card--error', related.length > 0);
      row.querySelector('[data-slot-issues]').innerHTML = related.map(issue => `<li>${escape(issue.message)}</li>`).join('');
      row.querySelector('[data-selection]').innerHTML = part
        ? `<a href="/components/${part.componentId}" target="_blank" rel="noopener">${escape(part.componentName)} ↗</a>${part.fixedQuantity ? '' : `<label class="cfg-qty">Количество <input aria-label="Количество: ${escape(row.dataset.typeName)}" type="number" min="${part.minQuantity}" max="${part.maxQuantity}" value="${escape(quantityChanges.get(String(part.buildPartitionId))?.value ?? part.quantity)}" data-quantity="${part.buildPartitionId}" name="quantities[${part.buildPartitionId}]"></label>`}`
        : `<p class="cfg-row__empty">${row.dataset.typeCode === 'CPU_COOLER' ? 'При необходимости — если нет боксового кулера' : 'Компонент пока не выбран'}</p>`;
      row.querySelector('[data-row-actions]').innerHTML = `${part ? `<strong>${money(part.subtotal)} BYN</strong>` : ''}<button class="cfg-choose" data-choose data-mutation type="button"><span aria-hidden="true">${part ? '↻' : '+'}</span><span>${part ? 'Заменить' : 'Выбрать'}</span></button>${part ? `<button class="cfg-remove" data-remove="${part.buildPartitionId}" data-mutation type="button" aria-label="Убрать: ${escape(part.componentName)}">×</button>` : ''}`;
    });
    $('[data-photo-hint]').textContent = 'Фотографии появятся на странице сборки.';
    $('[data-photos]').innerHTML = (build.images || []).map((image, index) => `<div class="cfg-photo"><img src="${escape(image.url)}" alt="Фото сборки ${index + 1}"><div class="cfg-photo__controls"><button type="button" data-move-photo="${image.id}" data-direction="first" data-mutation aria-label="Сделать обложкой">${index === 0 ? '★ Обложка' : '☆'}</button><button type="button" data-move-photo="${image.id}" data-direction="prev" data-mutation aria-label="Переместить раньше">←</button><button type="button" data-move-photo="${image.id}" data-direction="next" data-mutation aria-label="Переместить позже">→</button><button type="button" data-delete-photo="${image.id}" data-mutation aria-label="Удалить фотографию">×</button></div></div>`).join('');
  }

  async function saveName() {
    clearTimeout(nameTimer);
    if (!buildId || nameInput.value === savedName) return;
    const name = nameInput.value;
    return enqueue(() => request(`${api}/${buildId}`, 'PATCH', {name}));
  }

  nameInput.addEventListener('input', () => {
    clearTimeout(nameTimer);
    if (buildId) {
      saveState('Сохраним название…');
      nameTimer = setTimeout(() => saveName()?.catch(() => {}), 650);
    }
  });
  nameInput.addEventListener('blur', () => saveName()?.catch(() => {}));
  $('[data-retry]').addEventListener('click', () => retry?.().catch(() => {}));

  async function search() {
    const ticket = ++searchRequest;
    requestController?.abort();
    requestController = new AbortController();
    $('[data-picker-results]').innerHTML = '<div class="cfg-loading">Подбираем компоненты…</div>';
    const params = new URLSearchParams({type: pickerType, query: $('#picker-query').value, page: pickerPage});
    if (buildId) params.set('buildId', buildId);
    try {
      const response = await fetch(`${api}/components?${params}`, {headers: {'Accept': 'application/json'}, signal: requestController.signal});
      if (!response.ok) throw new Error(response.status === 401 ? 'Войди в аккаунт заново.' : 'Не удалось загрузить каталог. Попробуй ещё раз.');
      const data = await response.json();
      if (ticket !== searchRequest) return;
      pickerPages = data.totalPages;
      $('[data-picker-page]').textContent = data.totalElements ? `${data.page} / ${data.totalPages} · Найдено: ${data.totalElements}` : 'Ничего не найдено';
      $('[data-picker-prev]').disabled = data.page <= 1;
      $('[data-picker-next]').disabled = data.page >= data.totalPages;
      $('[data-picker-results]').innerHTML = data.items.length ? data.items.map(({component: c, issues}) =>
        `<article class="cfg-candidate"><img src="${escape(c.avatar)}" alt=""><div><h3><a href="/components/${c.id}" target="_blank" rel="noopener">${escape(c.name)} ↗</a></h3><p>${escape(c.producerName)} · ${c.stockQuantity > 0 ? 'В наличии: ' + c.stockQuantity : 'Нет в наличии'}</p><p class="cfg-candidate__hint ${issues.length ? 'is-error' : ''}">${issues.length ? issues.map(i => escape(i.message)).join('<br>') : buildId ? 'Нет известных конфликтов' : 'Совместимость проверим после выбора'}</p></div><div><div class="cfg-candidate__price">${money(c.price)} BYN</div><button class="cfg-choose" data-select-component="${c.id}" data-mutation type="button">${issues.length ? 'Выбрать всё равно' : '+ Выбрать'}</button></div></article>`).join('')
        : '<div class="cfg-loading">По этому запросу ничего нет. Попробуй другое название.</div>';
    } catch (error) {
      if (error.name !== 'AbortError' && ticket === searchRequest)
        $('[data-picker-results]').innerHTML = `<div class="cfg-loading">${escape(error.message)}</div>`;
    }
  }

  root.addEventListener('click', async event => {
    const choose = event.target.closest('[data-choose]');
    if (choose) {
      if (pending || loading) return;
      const row = choose.closest('.cfg-row');
      pickerType = row.dataset.typeId;
      $('#picker-title').textContent = row.dataset.typeName;
      $('#picker-query').value = '';
      pickerPage = 1;
      picker.showModal();
      search();
      return;
    }
    const select = event.target.closest('[data-select-component]');
    if (select) {
      const componentId = Number(select.dataset.selectComponent);
      try {
        await saveName();
        await flushQuantities();
        await enqueue(() => buildId
          ? request(`${api}/${buildId}/component`, 'POST', {componentId})
          : request(`${api}/start`, 'POST', {name: nameInput.value, componentId, draftKey}));
        picker.close();
      } catch (_) { }
      return;
    }
    const remove = event.target.closest('[data-remove]');
    if (remove) enqueue(() => request(`${api}/${buildId}/partitions/${remove.dataset.remove}`, 'DELETE')).catch(() => {});
    const deletePhoto = event.target.closest('[data-delete-photo]');
    const movePhoto = event.target.closest('[data-move-photo]');
    if (movePhoto) enqueue(async () => {
      const ids = workspace.build.images.map(image => image.id);
      const index = ids.findIndex(id => String(id) === movePhoto.dataset.movePhoto);
      const target = movePhoto.dataset.direction === 'first' ? 0 : Math.max(0, Math.min(ids.length - 1, index + (movePhoto.dataset.direction === 'prev' ? -1 : 1)));
      ids.splice(target, 0, ids.splice(index, 1)[0]);
      await request(`/api/v1/images/builds/${buildId}/order`, 'POST', ids);
      return request(`${api}/${buildId}`);
    }).catch(() => {});
    if (deletePhoto) enqueue(async () => {
      await request(`/api/v1/images/${deletePhoto.dataset.deletePhoto}`, 'DELETE');
      return request(`${api}/${buildId}`);
    }).catch(() => {});
  });

  function flushQuantities() {
    clearTimeout(quantityTimer);
    if (!quantityChanges.size) return Promise.resolve();
    if ([...quantityChanges.values()].some(entry => !entry.valid)) {
      toast('Проверь количество: оно должно быть в пределах, указанных для компонента.');
      return Promise.reject(new Error('Некорректное количество'));
    }
    const quantities = Object.fromEntries([...quantityChanges].map(([id, entry]) => [id, Number(entry.value)]));
    quantityChanges.clear();
    return enqueue(() => request(`${api}/${buildId}`, 'PATCH', {quantities}));
  }

  root.addEventListener('input', event => {
    const input = event.target.closest('[data-quantity]');
    if (!input) return;
    quantityChanges.set(input.dataset.quantity, {value: input.value, valid: input.validity.valid && input.value !== ''});
    clearTimeout(quantityTimer);
    saveState('Сохраним количество…');
    quantityTimer = setTimeout(() => flushQuantities().catch(() => {}), 400);
  });
  root.addEventListener('change', event => {
    if (event.target.matches('[data-quantity]')) flushQuantities().catch(() => {});
  });

  $('[data-picker-search]').addEventListener('submit', event => { event.preventDefault(); clearTimeout(searchTimer); pickerPage = 1; search(); });
  $('#picker-query').addEventListener('input', () => { clearTimeout(searchTimer); pickerPage = 1; searchTimer = setTimeout(search, 300); });
  $('[data-picker-prev]').addEventListener('click', () => { if (pickerPage > 1) { pickerPage--; search(); } });
  $('[data-picker-next]').addEventListener('click', () => { if (pickerPage < pickerPages) { pickerPage++; search(); } });
  $('[data-close-picker]').addEventListener('click', () => picker.close());
  picker.addEventListener('close', () => { requestController?.abort(); ++searchRequest; });
  [picker, completion].forEach(dialog => dialog.addEventListener('click', event => { if (event.target === dialog) { const r = dialog.getBoundingClientRect(); if (event.clientX < r.left || event.clientX > r.right || event.clientY < r.top || event.clientY > r.bottom) dialog.close(); } }));

  function showCompletion() {
    root.querySelectorAll('.cfg-steps > span').forEach((step, index) => step.classList.toggle('is-current', index === 1));
    const missing = workspace?.missing || ['Процессор', 'Материнская плата', 'Оперативная память', 'Накопитель', 'Блок питания', 'Корпус'];
    const errors = (workspace?.compatibility.issues || []).filter(issue => issue.severity === 'ERROR');
    const ready = Boolean(buildId && workspace?.compatibility.complete && workspace?.compatibility.compatible);
    $('#completion-title').textContent = ready ? 'Твой ПК готов к сборке' : 'Осталось немного';
    $('[data-completion-symbol]').textContent = ready ? '✓' : '◌';
    $('[data-completion-description]').textContent = ready
      ? 'Обязательные компоненты выбраны, известных несовместимостей нет. Выбери, кому будет доступна сборка.'
      : 'Черновик уже подождёт тебя в кабинете. Чтобы завершить сборку, добавь недостающие детали и устрани конфликты.';
    if (!buildId) $('[data-completion-description]').textContent = 'Начни с любой детали. Для завершения понадобятся основные компоненты ниже.';
    $('[data-completion-issues]').innerHTML = missing.map(label => `<li>＋ ${escape(label)}</li>`).join('')
      + errors.map(issue => `<li class="is-error">${escape(issue.message)}</li>`).join('')
      + (ready ? visibleIssues(workspace).filter(issue => issue.severity === 'WARNING').map(issue => `<li>${escape(issue.message)}</li>`).join('') : '');
    $('[data-completion-options]').hidden = !ready;
    $('[data-continue]').textContent = ready ? 'Вернуться к подбору' : 'Продолжить подбор';
    const visibility = workspace?.build.visibility || 'PRIVATE';
    root.querySelector(`input[name="completionVisibility"][value="${visibility}"]`).checked = true;
    if (!completion.open) completion.showModal();
  }

  $('[data-finish]').addEventListener('click', async () => {
    try { await saveName(); await flushQuantities(); await tail; if (!retry) showCompletion(); } catch (_) { }
  });
  $('[data-close-completion]').addEventListener('click', () => completion.close());
  completion.addEventListener('close', () => root.querySelectorAll('.cfg-steps > span').forEach((step, index) => step.classList.toggle('is-current', index === 0)));
  $('[data-continue]').addEventListener('click', () => completion.close());
  $('[data-confirm-finish]').addEventListener('click', async () => {
    try {
      const visibility = root.querySelector('input[name="completionVisibility"]:checked').value;
      await enqueue(() => request(`${api}/${buildId}/finish`, 'POST', {visibility}));
      window.location.assign(`/builds/${buildId}`);
    } catch (_) { }
  });

  $('#build-photos').addEventListener('change', async event => {
    const input = event.target;
    const files = [...input.files];
    if (!buildId) { input.value = ''; return; }
    if ((workspace?.build.images?.length || 0) + files.length > 5) { toast('Можно добавить не больше 5 фотографий.'); input.value = ''; return; }
    if (files.some(file => file.size > 5 * 1024 * 1024)) { toast('Каждая фотография должна быть не больше 5 МБ.'); input.value = ''; return; }
    for (const file of files) {
      const form = new FormData();
      form.append('file', file); form.append('objectType', 'BUILD'); form.append('objectId', buildId);
      try { await enqueue(async () => { await request('/api/v1/images/upload', 'POST', form); return request(`${api}/${buildId}`); }); }
      catch (_) { break; }
    }
    input.value = '';
  });

  window.addEventListener('beforeunload', event => {
    if (pending || retry || quantityChanges.size || (buildId && nameInput.value !== savedName)) { event.preventDefault(); event.returnValue = ''; }
  });

  if (buildId) {
    saveState('Загружаем сборку…');
    const load = () => request(`${api}/${buildId}`).then(data => { render(data); retry = null; })
      .catch(error => { retry = load; toast(error.message); })
      .finally(() => { loading = false; saveState(retry ? 'Не удалось загрузить сборку' : 'Изменения сохранены', Boolean(retry)); });
    load();
  } else saveState('Черновик ещё не создан');
})();
