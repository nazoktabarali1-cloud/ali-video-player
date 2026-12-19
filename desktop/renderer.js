const STORE_KEY = 'ali_player_win_prefs_v2';

const I18N = {
  fa: {
    videos: 'ویدیوها', folders: 'پوشه‌ها', playlists: 'لیست‌های پخش', audio: 'موسیقی',
    private: 'خصوصی', settings: 'تنظیمات',
    openFile: 'باز کردن فایل', openFolder: 'افزودن پوشه', openStream: 'پخش لینک استریم',
    sortNewest: 'جدیدترین', sortName: 'بر اساس نام', sortSize: 'بیشترین حجم',
    newPlaylist: '＋ لیست جدید', settingsTitle: 'تنظیمات Ali Player',
    language: 'زبان برنامه', languageDesc: 'تغییر جهت صفحه بین فارسی (RTL) و انگلیسی (LTR)',
    theme: 'تم ظاهری', dark: 'تاریک', light: 'روشن', accent: 'رنگ اصلی',
    persist: 'حفظ دائمی تنظیمات پخش', persistDesc: 'اکولایزر، فیلتر تصویر، سرعت و نسبت تصویر ذخیره شوند',
    privacyMode: 'حالت حریم خصوصی', privacyDesc: 'عدم ذخیره موقعیت پخش (Resume)',
    subtitleSize: 'اندازه پیش‌فرض زیرنویس', resetAll: 'بازنشانی تنظیمات ذخیره شده پخش',
    eqTitle: 'اکولایزر صوتی', filterTitle: 'فیلتر و تنظیم تصویر', subTitle: 'زیرنویس',
    normal: 'عادی', bw: 'سیاه‌وسفید', warm: 'گرم', cool: 'سرد',
    brightness: 'روشنایی', contrast: 'کنتراست', saturation: 'اشباع رنگ',
    loadSub: 'بارگذاری زیرنویس (SRT/VTT/ASS)', reset: 'بازنشانی',
    cancel: 'انصراف', confirm: 'تایید', close: 'بستن',
    alwaysSave: 'همیشه ذخیره شود', once: 'فقط این بار',
    empty: 'فایلی اینجا نیست. یک فایل/پوشه انتخاب کنید یا روی این صفحه بکشید (Drag & Drop).',
    searchPlaceholder: 'جستجو در فایل‌ها...', streamPrompt: 'لینک مستقیم ویدیو یا استریم را وارد کنید',
    playlistPrompt: 'نام لیست پخش جدید را وارد کنید',
    setPinPrompt: 'تنظیم رمز ۴ تا ۶ رقمی برای بخش خصوصی',
    unlockPinPrompt: 'رمز بخش خصوصی را وارد کنید',
    metadataTitle: 'اطلاعات فایل', addToPlaylistTitle: 'افزودن به لیست پخش'
  },
  en: {
    videos: 'Videos', folders: 'Folders', playlists: 'Playlists', audio: 'Audio',
    private: 'Private', settings: 'Settings',
    openFile: 'Open File', openFolder: 'Add Folder', openStream: 'Stream URL',
    sortNewest: 'Newest', sortName: 'Name', sortSize: 'Size',
    newPlaylist: '＋ New Playlist', settingsTitle: 'Ali Player Settings',
    language: 'Language', languageDesc: 'Switch between Persian (RTL) and English (LTR)',
    theme: 'Appearance', dark: 'Dark', light: 'Light', accent: 'Accent Color',
    persist: 'Always Remember Player Settings', persistDesc: 'Keep EQ, video filters, speed & aspect ratio',
    privacyMode: 'Privacy Mode', privacyDesc: 'Do not save resume history',
    subtitleSize: 'Default Subtitle Size', resetAll: 'Reset Saved Player Settings',
    eqTitle: 'Audio Equalizer', filterTitle: 'Image Filters', subTitle: 'Subtitles',
    normal: 'Normal', bw: 'B&W', warm: 'Warm', cool: 'Cool',
    brightness: 'Brightness', contrast: 'Contrast', saturation: 'Saturation',
    loadSub: 'Load Subtitle (SRT/VTT/ASS)', reset: 'Reset',
    cancel: 'Cancel', confirm: 'Confirm', close: 'Close',
    alwaysSave: 'Always Save', once: 'Once',
    empty: 'No files yet. Open a file/folder or Drag & Drop media here.',
    searchPlaceholder: 'Search media...', streamPrompt: 'Enter direct video or stream URL',
    playlistPrompt: 'Enter new playlist name',
    setPinPrompt: 'Set a 4-6 digit PIN for Private Vault',
    unlockPinPrompt: 'Enter PIN to unlock Private Vault',
    metadataTitle: 'File Metadata', addToPlaylistTitle: 'Add to Playlist'
  }
};

const defaultState = {
  lang: 'fa',
  theme: 'dark',
  accent: 'blue',
  sort: 'date',
  persistSettings: true,
  privacyMode: false,
  subSize: 22,
  eqEnabled: false,
  eqBands: [0, 0, 0, 0, 0],
  filterPreset: 'normal',
  brightness: 1,
  contrast: 1,
  saturation: 1,
  speed: 1,
  aspectIndex: 0,
  loop: false,
  shuffle: false,
  vaultPinHash: '',
  hiddenPaths: [],
  library: [],
  playlists: [],
  resumePositions: {}
};

function loadState() {
  try {
    return { ...defaultState, ...JSON.parse(localStorage.getItem(STORE_KEY) || '{}') };
  } catch {
    return { ...defaultState };
  }
}

let state = loadState();
let currentView = 'videos';
let selectedFolder = null;
let selectedPlaylistId = null;
let isVaultUnlocked = false;
let isPlayerLocked = false;
let activeQueue = [];
let activeIndex = -1;
let pointA = null;
let pointB = null;
let rotation = 0;
let zoom = 1;
let parsedSubtitles = [];
let subDelaySec = 0;
let audioCtx = null;
let eqFilters = [];
let eqSource = null;

const aspectModes = [
  { label: 'Fit', css: 'contain' },
  { label: 'Fill', css: 'fill' },
  { label: 'Zoom', css: 'cover' }
];
const speeds = [0.25, 0.5, 0.75, 1, 1.25, 1.5, 2];
const eqFreqs = [60, 230, 910, 3600, 14000];

const $ = (id) => document.getElementById(id);
const videoEl = $('videoEl');

async function sha256(str) {
  const buf = await crypto.subtle.digest('SHA-256', new TextEncoder().encode(str));
  return Array.from(new Uint8Array(buf)).map((b) => b.toString(16).padStart(2, '0')).join('');
}

function saveState() {
  localStorage.setItem(STORE_KEY, JSON.stringify(state));
}

function showToast(msg) {
  const t = $('toast');
  t.textContent = msg;
  t.classList.remove('hidden');
  clearTimeout(showToast._timer);
  showToast._timer = setTimeout(() => t.classList.add('hidden'), 2400);
}

function showHud(msg) {
  const h = $('hudBadge');
  h.textContent = msg;
  h.classList.remove('hidden');
  clearTimeout(showHud._timer);
  showHud._timer = setTimeout(() => h.classList.add('hidden'), 900);
}

function formatTime(sec) {
  if (!Number.isFinite(sec) || sec < 0) return '00:00';
  const s = Math.floor(sec);
  const h = Math.floor(s / 3600);
  const m = Math.floor((s % 3600) / 60);
  const r = s % 60;
  return h > 0
    ? `${h}:${String(m).padStart(2, '0')}:${String(r).padStart(2, '0')}`
    : `${String(m).padStart(2, '0')}:${String(r).padStart(2, '0')}`;
}

function formatSize(bytes) {
  if (!bytes) return 'Stream';
  const mb = bytes / (1024 * 1024);
  return mb >= 1024 ? `${(mb / 1024).toFixed(2)} GB` : `${mb.toFixed(1)} MB`;
}

function applyAppearance() {
  const dict = I18N[state.lang];
  document.documentElement.lang = state.lang;
  document.documentElement.dir = state.lang === 'fa' ? 'rtl' : 'ltr';
  document.documentElement.dataset.theme = state.theme;
  document.documentElement.dataset.accent = state.accent;

  document.querySelectorAll('[data-i18n]').forEach((el) => {
    const key = el.getAttribute('data-i18n');
    if (dict[key]) el.textContent = dict[key];
  });
  $('searchInput').placeholder = dict.searchPlaceholder;
  $('sortSelect').value = state.sort;
  $('chkPersist').checked = state.persistSettings;
  $('chkPrivacy').checked = state.privacyMode;
  $('rngSubSize').value = state.subSize;
  $('lblSubSize').textContent = `${state.subSize}px`;
  $('subtitleOverlay').style.fontSize = `${state.subSize}px`;

  document.querySelectorAll('[data-lang]').forEach((b) => b.classList.toggle('active', b.dataset.lang === state.lang));
  document.querySelectorAll('[data-theme-val]').forEach((b) => b.classList.toggle('active', b.dataset.themeVal === state.theme));
  document.querySelectorAll('[data-accent-val]').forEach((b) => b.classList.toggle('active', b.dataset.accentVal === state.accent));

  const saveLbl = state.persistSettings ? dict.alwaysSave : dict.once;
  $('btnEqSaveMode').textContent = saveLbl;
  $('btnFilterSaveMode').textContent = saveLbl;
  $('btnEqSaveMode').classList.toggle('active', state.persistSettings);
  $('btnFilterSaveMode').classList.toggle('active', state.persistSettings);
}

function openInfoModal(title, bodyHtml) {
  $('infoModalTitle').textContent = title;
  $('infoModalBody').innerHTML = bodyHtml;
  $('infoModalBackdrop').classList.remove('hidden');
}

$('infoModalClose').onclick = () => $('infoModalBackdrop').classList.add('hidden');

function openModal(title, onConfirm, isPassword = false) {
  $('modalTitle').textContent = title;
  $('modalInput').value = '';
  $('modalInput').type = isPassword ? 'password' : 'text';
  $('modalBackdrop').classList.remove('hidden');
  $('modalInput').focus();
  $('modalConfirm').onclick = () => {
    const val = $('modalInput').value.trim();
    $('modalBackdrop').classList.add('hidden');
    if (val) onConfirm(val);
  };
  $('modalCancel').onclick = () => $('modalBackdrop').classList.add('hidden');
}

function createMediaCard(item, queue, index, inPlaylistObj = null) {
  const isHidden = state.hiddenPaths.includes(item.path);
  const card = document.createElement('div');
  card.className = 'media-card glass';
  card.innerHTML = `
    <div class="card-thumb">${item.isAudio ? '🎵' : '▶'}</div>
    <div class="card-title">${item.name}</div>
    <div class="card-meta ltr">${item.folder || 'Local'} • ${formatSize(item.size)}</div>
    <div class="card-actions">
      ${inPlaylistObj
        ? `<button class="card-act-btn danger act-remove-pl" title="Remove">🗑</button>`
        : `<button class="card-act-btn act-add-pl" title="Add to Playlist">＋</button>`}
      ${!item.isAudio && !inPlaylistObj
        ? `<button class="card-act-btn act-hide" title="Hide/Unhide">${isHidden ? '🔓' : '🔒'}</button>`
        : ''}
      <button class="card-act-btn act-info" title="Info">ⓘ</button>
    </div>
  `;

  card.onclick = () => playQueue(queue, index);
  card.querySelector('.act-info').onclick = (e) => {
    e.stopPropagation();
    const isFa = state.lang === 'fa';
    openInfoModal(
      I18N[state.lang].metadataTitle,
      `<div><b>${isFa ? 'نام' : 'Name'}:</b> ${item.name}</div>
       <div><b>${isFa ? 'پوشه' : 'Folder'}:</b> ${item.folder || 'Local'}</div>
       <div class="ltr"><b>${isFa ? 'حجم' : 'Size'}:</b> ${formatSize(item.size)}</div>
       <div class="ltr"><b>${isFa ? 'نوع' : 'Type'}:</b> ${item.isAudio ? 'Audio' : 'Video'}</div>
       <div class="ltr"><b>${isFa ? 'مسیر' : 'Path'}:</b> ${item.path}</div>`
    );
  };

  const hideBtn = card.querySelector('.act-hide');
  if (hideBtn) {
    hideBtn.onclick = (e) => {
      e.stopPropagation();
      if (state.hiddenPaths.includes(item.path)) {
        state.hiddenPaths = state.hiddenPaths.filter((p) => p !== item.path);
      } else {
        state.hiddenPaths.push(item.path);
      }
      saveState();
      renderLibrary();
    };
  }

  const addPlBtn = card.querySelector('.act-add-pl');
  if (addPlBtn) {
    addPlBtn.onclick = (e) => {
      e.stopPropagation();
      if (!state.playlists.length) {
        openModal(I18N[state.lang].playlistPrompt, (name) => {
          state.playlists.push({ id: String(Date.now()), name, paths: [item.path] });
          saveState();
          showToast(state.lang === 'fa' ? `به «${name}» اضافه شد` : `Added to ${name}`);
        });
        return;
      }
      const html = state.playlists.map((pl) =>
        `<button class="btn-ghost full" data-pick-pl="${pl.id}">${pl.name} (${pl.paths.length})</button>`
      ).join('');
      openInfoModal(I18N[state.lang].addToPlaylistTitle, html);
      document.querySelectorAll('[data-pick-pl]').forEach((btn) => {
        btn.onclick = () => {
          const target = state.playlists.find((p) => p.id === btn.dataset.pickPl);
          if (target && !target.paths.includes(item.path)) {
            target.paths.push(item.path);
            saveState();
          }
          $('infoModalBackdrop').classList.add('hidden');
          showToast(state.lang === 'fa' ? `به «${target.name}» اضافه شد` : `Added to ${target.name}`);
        };
      });
    };
  }

  const remPlBtn = card.querySelector('.act-remove-pl');
  if (remPlBtn && inPlaylistObj) {
    remPlBtn.onclick = (e) => {
      e.stopPropagation();
      inPlaylistObj.paths = inPlaylistObj.paths.filter((p) => p !== item.path);
      saveState();
      renderLibrary();
    };
  }

  return card;
}

function renderLibrary() {
  const grid = $('dropZone');
  grid.innerHTML = '';
  const dict = I18N[state.lang];
  const q = $('searchInput').value.trim().toLowerCase();

  $('btnCreatePlaylist').classList.toggle('hidden', currentView !== 'playlists' || !!selectedPlaylistId);
  const showBack = (currentView === 'folders' && !!selectedFolder) || (currentView === 'playlists' && !!selectedPlaylistId);
  $('btnBackSubView').classList.toggle('hidden', !showBack);
  $('subViewTitle').classList.toggle('hidden', !showBack);

  const sortList = (arr) => arr.sort((a, b) => {
    if (state.sort === 'name') return a.name.localeCompare(b.name);
    if (state.sort === 'size') return (b.size || 0) - (a.size || 0);
    return (b.mtime || 0) - (a.mtime || 0);
  });

  if (currentView === 'folders' && !selectedFolder) {
    const publicVideos = state.library.filter((m) => !m.isAudio && !state.hiddenPaths.includes(m.path));
    const groups = {};
    publicVideos.forEach((m) => {
      const key = m.folder || 'Local';
      if (!groups[key]) groups[key] = [];
      groups[key].push(m);
    });
    const keys = Object.keys(groups).sort((a, b) => a.localeCompare(b));
    if (!keys.length) {
      grid.innerHTML = `<div class="empty-state"><div class="empty-icon">📁</div><p>${dict.empty}</p></div>`;
      return;
    }
    keys.forEach((folderName) => {
      const card = document.createElement('div');
      card.className = 'media-card glass';
      card.innerHTML = `<div class="card-thumb">📁</div><div class="card-title">${folderName}</div><div class="card-meta">${groups[folderName].length} videos</div>`;
      card.onclick = () => { selectedFolder = folderName; renderLibrary(); };
      grid.appendChild(card);
    });
    return;
  }

  if (currentView === 'playlists' && !selectedPlaylistId) {
    if (!state.playlists.length) {
      grid.innerHTML = `<div class="empty-state"><div class="empty-icon">📑</div><p>${dict.empty}</p></div>`;
      return;
    }
    state.playlists.forEach((pl) => {
      const card = document.createElement('div');
      card.className = 'media-card glass';
      card.innerHTML = `
        <div class="card-thumb">📑</div>
        <div class="card-title">${pl.name}</div>
        <div class="card-meta">${pl.paths.length} items</div>
        <div class="card-actions"><button class="card-act-btn danger act-del-pl">🗑</button></div>
      `;
      card.onclick = () => { selectedPlaylistId = pl.id; renderLibrary(); };
      card.querySelector('.act-del-pl').onclick = (e) => {
        e.stopPropagation();
        state.playlists = state.playlists.filter((x) => x.id !== pl.id);
        saveState();
        renderLibrary();
      };
      grid.appendChild(card);
    });
    return;
  }

  let list = [];
  let activePl = null;
  if (currentView === 'videos') {
    list = state.library.filter((m) => !m.isAudio && !state.hiddenPaths.includes(m.path));
  } else if (currentView === 'folders' && selectedFolder) {
    $('subViewTitle').textContent = selectedFolder;
    list = state.library.filter((m) => !m.isAudio && !state.hiddenPaths.includes(m.path) && (m.folder || 'Local') === selectedFolder);
  } else if (currentView === 'playlists' && selectedPlaylistId) {
    activePl = state.playlists.find((p) => p.id === selectedPlaylistId) || null;
    $('subViewTitle').textContent = activePl ? activePl.name : '';
    const map = new Map(state.library.map((m) => [m.path, m]));
    list = activePl ? activePl.paths.map((p) => map.get(p)).filter(Boolean) : [];
  } else if (currentView === 'audio') {
    list = state.library.filter((m) => m.isAudio);
  } else if (currentView === 'private') {
    list = state.library.filter((m) => !m.isAudio && state.hiddenPaths.includes(m.path));
  }

  if (q) list = list.filter((m) => m.name.toLowerCase().includes(q) || (m.folder || '').toLowerCase().includes(q));
  sortList(list);

  if (!list.length) {
    grid.innerHTML = `<div class="empty-state"><div class="empty-icon">🎬</div><p>${dict.empty}</p></div>`;
    return;
  }

  list.forEach((item, idx) => {
    grid.appendChild(createMediaCard(item, list, idx, activePl));
  });
}

function addItemsToLibrary(items) {
  let added = 0;
  for (const item of items) {
    if (!state.library.some((x) => x.path === item.path)) {
      state.library.unshift(item);
      added++;
    }
  }
  saveState();
  renderLibrary();
  if (added > 0) showToast(state.lang === 'fa' ? `${added} فایل اضافه شد` : `${added} file(s) added`);
}

function ensureEqualizer() {
  if (audioCtx) return;
  audioCtx = new (window.AudioContext || window.webkitAudioContext)();
  eqSource = audioCtx.createMediaElementSource(videoEl);
  eqFilters = eqFreqs.map((freq, i) => {
    const f = audioCtx.createBiquadFilter();
    f.type = i === 0 ? 'lowshelf' : i === eqFreqs.length - 1 ? 'highshelf' : 'peaking';
    f.frequency.value = freq;
    f.gain.value = state.eqEnabled ? (state.eqBands[i] || 0) : 0;
    return f;
  });
  eqSource.connect(eqFilters[0]);
  for (let i = 0; i < eqFilters.length - 1; i++) eqFilters[i].connect(eqFilters[i + 1]);
  eqFilters[eqFilters.length - 1].connect(audioCtx.destination);

  const container = $('eqBandsContainer');
  container.innerHTML = '';
  eqFreqs.forEach((freq, i) => {
    const row = document.createElement('div');
    row.className = 'eq-band-row';
    const lbl = freq >= 1000 ? `${freq / 1000}kHz` : `${freq}Hz`;
    row.innerHTML = `<span style="width:46px">${lbl}</span><input type="range" min="-12" max="12" step="1" value="${state.eqBands[i] || 0}" />`;
    const input = row.querySelector('input');
    input.oninput = () => {
      state.eqBands[i] = Number(input.value);
      applyEq();
      if (state.persistSettings) saveState();
    };
    container.appendChild(row);
  });
}

function applyEq() {
  if (!eqFilters.length) return;
  eqFilters.forEach((f, i) => {
    f.gain.value = state.eqEnabled ? (state.eqBands[i] || 0) : 0;
  });
  $('chkEqEnabled').checked = state.eqEnabled;
}

function applyVideoFilters() {
  let preset = '';
  if (state.filterPreset === 'bw') preset = 'grayscale(1) ';
  if (state.filterPreset === 'warm') preset = 'sepia(0.35) ';
  if (state.filterPreset === 'cool') preset = 'hue-rotate(15deg) ';
  videoEl.style.filter = `${preset}brightness(${state.brightness}) contrast(${state.contrast}) saturate(${state.saturation})`;
  $('rngBright').value = state.brightness;
  $('rngContrast').value = state.contrast;
  $('rngSat').value = state.saturation;
  document.querySelectorAll('[data-filter]').forEach((b) => b.classList.toggle('active', b.dataset.filter === state.filterPreset));
}

function applyTransform() {
  videoEl.style.transform = `rotate(${rotation}deg) scale(${zoom})`;
  videoEl.style.objectFit = aspectModes[state.aspectIndex].css;
  $('btnAspect').textContent = aspectModes[state.aspectIndex].label;
}

function playQueue(queue, index) {
  activeQueue = queue;
  activeIndex = index;
  const item = queue[index];
  if (!item) return;

  isPlayerLocked = false;
  $('playerTopBar').classList.remove('hidden');
  $('playerBottomBar').classList.remove('hidden');
  $('btnUnlockPlayer').classList.add('hidden');

  pointA = null;
  pointB = null;
  rotation = 0;
  zoom = 1;
  parsedSubtitles = [];
  subDelaySec = 0;
  $('lblSubDelay').textContent = '0.0s';
  $('subtitleOverlay').textContent = '';

  $('playerTitle').textContent = item.name;
  $('audioTitleDisplay').textContent = item.name;
  $('audioArtStage').classList.toggle('hidden', !item.isAudio);
  $('playerView').classList.remove('hidden');

  const src = item.isStream ? item.path : `file:///${item.path.replace(/\\/g, '/')}`;
  videoEl.src = src;
  videoEl.playbackRate = state.speed;
  $('btnSpeed').textContent = `${state.speed}x`;
  $('btnLoop').classList.toggle('active', state.loop);
  $('btnShuffle').classList.toggle('active', state.shuffle);
  applyVideoFilters();
  applyTransform();

  const savedPos = !state.privacyMode ? (state.resumePositions[item.path] || 0) : 0;
  videoEl.onloadedmetadata = () => {
    if (savedPos > 2 && savedPos < videoEl.duration - 5) videoEl.currentTime = savedPos;
    videoEl.play().catch(() => {});
  };
  ensureEqualizer();
  if (audioCtx && audioCtx.state === 'suspended') audioCtx.resume();
  applyEq();
}

function playNext() {
  if (activeQueue.length <= 1) return;
  if (state.shuffle) activeIndex = Math.floor(Math.random() * activeQueue.length);
  else activeIndex = (activeIndex + 1) % activeQueue.length;
  playQueue(activeQueue, activeIndex);
}

function playPrev() {
  if (activeQueue.length <= 1) return;
  activeIndex = (activeIndex - 1 + activeQueue.length) % activeQueue.length;
  playQueue(activeQueue, activeIndex);
}

function parseSrtTime(t) {
  const m = t.trim().match(/(\d+):(\d+):(\d+)[,.](\d+)/);
  if (!m) return 0;
  return Number(m[1]) * 3600 + Number(m[2]) * 60 + Number(m[3]) + Number(m[4]) / 1000;
}

function parseAssTime(t) {
  const m = t.trim().match(/(\d+):(\d{2}):(\d{2})\.(\d{2})/);
  if (!m) return 0;
  return Number(m[1]) * 3600 + Number(m[2]) * 60 + Number(m[3]) + Number(m[4]) / 100;
}

function parseSubtitleText(raw, ext = 'srt') {
  if (ext === 'ass' || ext === 'ssa') {
    const cues = [];
    for (const line of raw.split(/\r?\n/)) {
      if (!line.startsWith('Dialogue:')) continue;
      const parts = line.split(',');
      if (parts.length < 10) continue;
      cues.push({
        start: parseAssTime(parts[1]),
        end: parseAssTime(parts[2]),
        text: parts.slice(9).join(',').replace(/\{[^}]*\}/g, '').replace(/\\N/g, '\n')
      });
    }
    return cues;
  }

  const blocks = raw.replace(/\r/g, '').replace(/^WEBVTT\s*/i, '').split(/\n\n+/);
  const cues = [];
  for (const block of blocks) {
    const lines = block.split('\n').filter(Boolean);
    const timeLineIdx = lines.findIndex((l) => l.includes('-->'));
    if (timeLineIdx < 0) continue;
    const [startStr, endStr] = lines[timeLineIdx].split('-->');
    cues.push({
      start: parseSrtTime(startStr),
      end: parseSrtTime(endStr),
      text: lines.slice(timeLineIdx + 1).join('\n').replace(/<[^>]+>/g, '')
    });
  }
  return cues;
}

// Titlebar
$('btnMinimize').onclick = () => window.aliAPI.minimize();
$('btnMaximize').onclick = () => window.aliAPI.maximize();
$('btnClose').onclick = () => window.aliAPI.close();

// Sidebar Navigation
document.querySelectorAll('.nav-item').forEach((btn) => {
  btn.onclick = () => {
    const targetView = btn.dataset.view;
    if (targetView === 'private' && !isVaultUnlocked) {
      const promptMsg = state.vaultPinHash ? I18N[state.lang].unlockPinPrompt : I18N[state.lang].setPinPrompt;
      openModal(promptMsg, async (pin) => {
        if (!/^\d{4,6}$/.test(pin)) {
          showToast(state.lang === 'fa' ? 'رمز باید ۴ تا ۶ رقم باشد' : 'PIN must be 4-6 digits');
          return;
        }
        const hash = await sha256(pin);
        if (!state.vaultPinHash) {
          state.vaultPinHash = hash;
          saveState();
          isVaultUnlocked = true;
        } else if (state.vaultPinHash === hash) {
          isVaultUnlocked = true;
        } else {
          showToast(state.lang === 'fa' ? 'رمز اشتباه است' : 'Incorrect PIN');
          return;
        }
        document.querySelectorAll('.nav-item').forEach((b) => b.classList.remove('active'));
        btn.classList.add('active');
        currentView = 'private';
        selectedFolder = null;
        selectedPlaylistId = null;
        $('libraryView').classList.add('active');
        $('settingsView').classList.remove('active');
        renderLibrary();
      }, true);
      return;
    }

    document.querySelectorAll('.nav-item').forEach((b) => b.classList.remove('active'));
    btn.classList.add('active');
    currentView = targetView;
    selectedFolder = null;
    selectedPlaylistId = null;
    $('libraryView').classList.toggle('active', currentView !== 'settings');
    $('settingsView').classList.toggle('active', currentView === 'settings');
    renderLibrary();
  };
});

$('btnBackSubView').onclick = () => {
  if (currentView === 'folders') selectedFolder = null;
  if (currentView === 'playlists') selectedPlaylistId = null;
  renderLibrary();
};

// Library actions
$('btnOpenFile').onclick = async () => addItemsToLibrary(await window.aliAPI.openMediaDialog());
$('btnOpenFolder').onclick = async () => addItemsToLibrary(await window.aliAPI.openFolderDialog());
$('searchInput').oninput = renderLibrary;
$('sortSelect').onchange = (e) => { state.sort = e.target.value; saveState(); renderLibrary(); };

$('btnOpenStream').onclick = () => {
  openModal(I18N[state.lang].streamPrompt, (url) => {
    const item = { path: url, name: url.split('/').pop() || 'Online Stream', folder: 'Stream', size: 0, mtime: Date.now(), isStream: true, isAudio: false };
    playQueue([item], 0);
  });
};

$('btnCreatePlaylist').onclick = () => {
  openModal(I18N[state.lang].playlistPrompt, (name) => {
    state.playlists.push({ id: String(Date.now()), name, paths: [] });
    saveState();
    renderLibrary();
  });
};

// Drag & Drop support
document.body.addEventListener('dragover', (e) => e.preventDefault());
document.body.addEventListener('drop', (e) => {
  e.preventDefault();
  const files = Array.from(e.dataTransfer.files || []);
  const items = files.map((f) => ({
    path: f.path,
    name: f.name,
    folder: 'Dropped',
    size: f.size,
    mtime: Date.now(),
    isAudio: /\.(mp3|aac|flac|wav|m4a|ogg)$/i.test(f.name)
  }));
  if (items.length) {
    addItemsToLibrary(items);
    playQueue(items, 0);
  }
});

// Settings controls
document.querySelectorAll('[data-lang]').forEach((b) => {
  b.onclick = () => { state.lang = b.dataset.lang; saveState(); applyAppearance(); renderLibrary(); };
});
document.querySelectorAll('[data-theme-val]').forEach((b) => {
  b.onclick = () => { state.theme = b.dataset.themeVal; saveState(); applyAppearance(); };
});
document.querySelectorAll('[data-accent-val]').forEach((b) => {
  b.onclick = () => { state.accent = b.dataset.accentVal; saveState(); applyAppearance(); };
});
$('chkPersist').onchange = (e) => { state.persistSettings = e.target.checked; saveState(); applyAppearance(); };
$('chkPrivacy').onchange = (e) => { state.privacyMode = e.target.checked; saveState(); };
$('rngSubSize').oninput = (e) => { state.subSize = Number(e.target.value); saveState(); applyAppearance(); };
$('btnResetSettings').onclick = () => {
  state = { ...state, eqEnabled: false, eqBands: [0, 0, 0, 0, 0], filterPreset: 'normal', brightness: 1, contrast: 1, saturation: 1, speed: 1, aspectIndex: 0, loop: false, shuffle: false };
  saveState();
  applyEq();
  applyVideoFilters();
  showToast(state.lang === 'fa' ? 'تنظیمات پخش بازنشانی شد' : 'Player settings reset');
};

// Player controls & Lock
$('btnLockPlayer').onclick = () => {
  isPlayerLocked = true;
  $('playerTopBar').classList.add('hidden');
  $('playerBottomBar').classList.add('hidden');
  ['eqPanel', 'filterPanel', 'subPanel'].forEach((id) => $(id).classList.add('hidden'));
  $('btnUnlockPlayer').classList.remove('hidden');
};
$('btnUnlockPlayer').onclick = () => {
  isPlayerLocked = false;
  $('playerTopBar').classList.remove('hidden');
  $('playerBottomBar').classList.remove('hidden');
  $('btnUnlockPlayer').classList.add('hidden');
};
$('btnBackPlayer').onclick = () => {
  videoEl.pause();
  $('playerView').classList.add('hidden');
  ['eqPanel', 'filterPanel', 'subPanel'].forEach((id) => $(id).classList.add('hidden'));
};
$('btnPlayPause').onclick = () => (videoEl.paused ? videoEl.play() : videoEl.pause());
$('btnRewind').onclick = () => { videoEl.currentTime = Math.max(0, videoEl.currentTime - 10); showHud('-10s'); };
$('btnForward').onclick = () => { videoEl.currentTime = Math.min(videoEl.duration || 0, videoEl.currentTime + 10); showHud('+10s'); };
$('btnPrev').onclick = playPrev;
$('btnNext').onclick = playNext;
$('btnFrameBack').onclick = () => { videoEl.pause(); videoEl.currentTime = Math.max(0, videoEl.currentTime - 0.033); };
$('btnFrameFwd').onclick = () => { videoEl.pause(); videoEl.currentTime = Math.min(videoEl.duration || 0, videoEl.currentTime + 0.033); };

$('btnAB').onclick = () => {
  if (pointA === null) { pointA = videoEl.currentTime; $('btnAB').textContent = `A: ${formatTime(pointA)}`; }
  else if (pointB === null && videoEl.currentTime > pointA) { pointB = videoEl.currentTime; $('btnAB').textContent = 'A-B'; $('btnAB').classList.add('active'); }
  else { pointA = null; pointB = null; $('btnAB').textContent = 'A-B'; $('btnAB').classList.remove('active'); }
};

$('btnMute').onclick = () => { videoEl.muted = !videoEl.muted; $('btnMute').textContent = videoEl.muted ? '🔇' : '🔊'; };
$('volSlider').oninput = (e) => { videoEl.volume = Number(e.target.value); videoEl.muted = false; $('btnMute').textContent = '🔊'; };
$('btnShuffle').onclick = () => { state.shuffle = !state.shuffle; $('btnShuffle').classList.toggle('active', state.shuffle); if (state.persistSettings) saveState(); };
$('btnLoop').onclick = () => { state.loop = !state.loop; $('btnLoop').classList.toggle('active', state.loop); if (state.persistSettings) saveState(); };
$('btnSpeed').onclick = () => {
  const next = speeds[(speeds.indexOf(state.speed) + 1) % speeds.length];
  state.speed = next;
  videoEl.playbackRate = next;
  $('btnSpeed').textContent = `${next}x`;
  if (state.persistSettings) saveState();
};
$('btnRotate').onclick = () => { rotation = (rotation + 90) % 360; applyTransform(); };
$('btnZoom').onclick = () => { zoom = zoom < 1.2 ? 1.4 : zoom < 1.7 ? 1.8 : 1; applyTransform(); };
$('btnAspect').onclick = () => { state.aspectIndex = (state.aspectIndex + 1) % aspectModes.length; applyTransform(); if (state.persistSettings) saveState(); };
$('btnFullscreen').onclick = () => {
  if (!document.fullscreenElement) $('playerView').requestFullscreen();
  else document.exitFullscreen();
};

$('seekSlider').oninput = (e) => {
  if (videoEl.duration) videoEl.currentTime = (Number(e.target.value) / 1000) * videoEl.duration;
};

videoEl.onplay = () => { $('btnPlayPause').textContent = '⏸'; };
videoEl.onpause = () => { $('btnPlayPause').textContent = '▶'; };
videoEl.onended = () => {
  if (state.loop) { videoEl.currentTime = 0; videoEl.play(); }
  else playNext();
};
videoEl.ontimeupdate = () => {
  const cur = videoEl.currentTime;
  const dur = videoEl.duration || 0;
  $('lblCurrent').textContent = formatTime(cur);
  $('lblDuration').textContent = formatTime(dur);
  if (dur > 0) $('seekSlider').value = Math.floor((cur / dur) * 1000);
  if (pointA !== null && pointB !== null && cur >= pointB) videoEl.currentTime = pointA;

  const activeItem = activeQueue[activeIndex];
  if (activeItem && dur > 0 && !state.privacyMode) {
    state.resumePositions[activeItem.path] = cur;
    if (Math.floor(cur) % 5 === 0) saveState();
  }

  if ($('chkSubEnabled').checked && parsedSubtitles.length) {
    const t = cur - subDelaySec;
    const cue = parsedSubtitles.find((c) => t >= c.start && t <= c.end);
    $('subtitleOverlay').textContent = cue ? cue.text : '';
  } else {
    $('subtitleOverlay').textContent = '';
  }
};

function togglePanel(id) {
  ['eqPanel', 'filterPanel', 'subPanel'].forEach((p) => {
    if (p === id) $(p).classList.toggle('hidden');
    else $(p).classList.add('hidden');
  });
}
$('btnEqMenu').onclick = () => { ensureEqualizer(); togglePanel('eqPanel'); };
$('btnFilterMenu').onclick = () => togglePanel('filterPanel');
$('btnSubMenu').onclick = () => togglePanel('subPanel');

$('chkEqEnabled').onchange = (e) => { state.eqEnabled = e.target.checked; applyEq(); if (state.persistSettings) saveState(); };
$('btnEqSaveMode').onclick = () => { state.persistSettings = !state.persistSettings; saveState(); applyAppearance(); };
$('btnEqReset').onclick = () => { state.eqEnabled = false; state.eqBands = [0, 0, 0, 0, 0]; applyEq(); if (state.persistSettings) saveState(); };

document.querySelectorAll('[data-filter]').forEach((b) => {
  b.onclick = () => { state.filterPreset = b.dataset.filter; applyVideoFilters(); if (state.persistSettings) saveState(); };
});
$('rngBright').oninput = (e) => { state.brightness = Number(e.target.value); applyVideoFilters(); if (state.persistSettings) saveState(); };
$('rngContrast').oninput = (e) => { state.contrast = Number(e.target.value); applyVideoFilters(); if (state.persistSettings) saveState(); };
$('rngSat').oninput = (e) => { state.saturation = Number(e.target.value); applyVideoFilters(); if (state.persistSettings) saveState(); };
$('btnFilterSaveMode').onclick = () => { state.persistSettings = !state.persistSettings; saveState(); applyAppearance(); };
$('btnFilterReset').onclick = () => { state.filterPreset = 'normal'; state.brightness = 1; state.contrast = 1; state.saturation = 1; applyVideoFilters(); if (state.persistSettings) saveState(); };

$('btnLoadSub').onclick = async () => {
  const sub = await window.aliAPI.openSubtitleDialog();
  if (sub) {
    parsedSubtitles = parseSubtitleText(sub.content, sub.ext);
    subDelaySec = 0;
    $('lblSubDelay').textContent = '0.0s';
    showToast(`${sub.name} loaded`);
  }
};
$('btnSubDelayMinus').onclick = () => { subDelaySec -= 0.5; $('lblSubDelay').textContent = `${subDelaySec.toFixed(1)}s`; };
$('btnSubDelayPlus').onclick = () => { subDelaySec += 0.5; $('lblSubDelay').textContent = `${subDelaySec.toFixed(1)}s`; };

$('btnScreenshot').onclick = async () => {
  if (!videoEl.videoWidth) return;
  const canvas = document.createElement('canvas');
  canvas.width = videoEl.videoWidth;
  canvas.height = videoEl.videoHeight;
  canvas.getContext('2d').drawImage(videoEl, 0, 0);
  const out = await window.aliAPI.saveScreenshot(canvas.toDataURL('image/png'));
  showToast(state.lang === 'fa' ? `ذخیره شد: ${out}` : `Saved: ${out}`);
};

document.addEventListener('keydown', (e) => {
  if ($('playerView').classList.contains('hidden') || !$('modalBackdrop').classList.contains('hidden') || isPlayerLocked) return;
  switch (e.key.toLowerCase()) {
    case ' ':
    case 'k': e.preventDefault(); $('btnPlayPause').click(); break;
    case 'arrowleft':
    case 'j': $('btnRewind').click(); break;
    case 'arrowright':
    case 'l': $('btnForward').click(); break;
    case 'arrowup': videoEl.volume = Math.min(1, videoEl.volume + 0.05); $('volSlider').value = videoEl.volume; showHud(`${Math.round(videoEl.volume * 100)}%`); break;
    case 'arrowdown': videoEl.volume = Math.max(0, videoEl.volume - 0.05); $('volSlider').value = videoEl.volume; showHud(`${Math.round(videoEl.volume * 100)}%`); break;
    case 'm': $('btnMute').click(); break;
    case 'f': $('btnFullscreen').click(); break;
    case 'r': $('btnLoop').click(); break;
    case 's': $('btnShuffle').click(); break;
    case 'n': playNext(); break;
    case 'p': playPrev(); break;
    case 'escape': $('btnBackPlayer').click(); break;
  }
});

// Check Crash Recovery on Startup
(async () => {
  const report = await window.aliAPI.getCrashReport();
  if (report) {
    openInfoModal(
      state.lang === 'fa' ? 'بازیابی پس از خطا' : 'Crash Recovery',
      `<pre class="ltr" style="white-space:pre-wrap;font-size:11px;">${report}</pre>`
    );
    await window.aliAPI.clearCrashReport();
  }
})();

applyAppearance();
renderLibrary();
