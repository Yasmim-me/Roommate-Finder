const state = {
    token: localStorage.getItem('rf_token'),
    uid: localStorage.getItem('rf_uid'),
    email: localStorage.getItem('rf_email'),
    authMode: 'login',
    matches: [],
    activeMatch: null,
    profilePhoto: null,
    postPhoto: null,
    reportTarget: null,
    reportMatch: null
};

const $ = selector => document.querySelector(selector);
const $$ = selector => [...document.querySelectorAll(selector)];

document.addEventListener('DOMContentLoaded', () => {
    bindEvents();
    if (state.token) enterApp();
    else showAuth();
});

function bindEvents() {
    $('#login-tab').addEventListener('click', () => setAuthMode('login'));
    $('#register-tab').addEventListener('click', () => setAuthMode('register'));
    $('#auth-form').addEventListener('submit', submitAuth);
    $('#logout-btn').addEventListener('click', logout);
    $$('#main-nav [data-view]').forEach(button => button.addEventListener('click', () => navigate(button.dataset.view)));
    $('#filter-form').addEventListener('submit', event => { event.preventDefault(); loadSearch(); });
    $('#clear-filters').addEventListener('click', () => { $('#filter-form').reset(); loadSearch(); });
    $('#profile-form').addEventListener('submit', event => { event.preventDefault(); saveProfile(true); });
    $('#save-draft').addEventListener('click', () => saveProfile(false));
    $('#profile-photo-file').addEventListener('change', async event => state.profilePhoto = await imageData(event.target.files[0]));
    $('#toggle-post-form').addEventListener('click', () => $('#post-form').classList.remove('hidden'));
    $('#cancel-post').addEventListener('click', () => { $('#post-form').reset(); $('#post-form').classList.add('hidden'); });
    $('#post-form').addEventListener('submit', createPost);
    $('#post-photo-file').addEventListener('change', async event => state.postPhoto = await imageData(event.target.files[0]));
    $('#message-form').addEventListener('submit', sendMessage);
    $('#report-form').addEventListener('submit', submitReport);
    $('#cancel-report').addEventListener('click', () => $('#report-dialog').close());
}

function setAuthMode(mode) {
    state.authMode = mode;
    $('#login-tab').classList.toggle('active', mode === 'login');
    $('#register-tab').classList.toggle('active', mode === 'register');
    $('#auth-submit').textContent = mode === 'login' ? 'Log in' : 'Create account';
    $('#auth-password').autocomplete = mode === 'login' ? 'current-password' : 'new-password';
    $('#auth-help').innerHTML = mode === 'login'
        ? 'Only verified <strong>@csusm.edu</strong> accounts can enter.'
        : 'We will send a verification link to your CSUSM inbox.';
}

async function submitAuth(event) {
    event.preventDefault();
    const button = $('#auth-submit');
    button.disabled = true;
    try {
        const credentials = { email: $('#auth-email').value, password: $('#auth-password').value };
        const result = await api(`/api/auth/${state.authMode}`, { method: 'POST', body: credentials, anonymous: true });
        if (state.authMode === 'register') {
            toast(result.message);
            setAuthMode('login');
            $('#auth-password').value = '';
            return;
        }
        state.token = result.idToken;
        state.uid = result.uid;
        state.email = result.email;
        localStorage.setItem('rf_token', state.token);
        localStorage.setItem('rf_uid', state.uid);
        localStorage.setItem('rf_email', state.email);
        enterApp();
    } catch (error) {
        toast(error.message, true);
    } finally {
        button.disabled = false;
    }
}

function enterApp() {
    $('#auth-view').classList.add('hidden');
    $('#app-view').classList.remove('hidden');
    $('#account-email').textContent = state.email || 'Verified student';
    navigate('discover');
}

function showAuth() {
    $('#app-view').classList.add('hidden');
    $('#auth-view').classList.remove('hidden');
}

function logout() {
    ['rf_token', 'rf_uid', 'rf_email'].forEach(key => localStorage.removeItem(key));
    state.token = state.uid = state.email = null;
    state.matches = [];
    state.activeMatch = null;
    showAuth();
    toast('You have been logged out.');
}

async function navigate(view) {
    $$('.view').forEach(section => section.classList.add('hidden'));
    $(`#${view}-view`).classList.remove('hidden');
    $$('#main-nav [data-view]').forEach(button => button.classList.toggle('active', button.dataset.view === view));
    try {
        if (view === 'discover') await loadSearch();
        if (view === 'profile') await loadProfile();
        if (view === 'posts') await loadPosts();
        if (view === 'matches') await loadMatches();
        if (view === 'messages') await loadConversations();
    } catch (error) {
        toast(error.message, true);
    }
}

async function api(path, options = {}) {
    const headers = { 'Content-Type': 'application/json', ...(options.headers || {}) };
    if (!options.anonymous && state.token) headers.Authorization = `Bearer ${state.token}`;
    const response = await fetch(path, {
        method: options.method || 'GET',
        headers,
        body: options.body === undefined ? undefined : JSON.stringify(options.body)
    });
    if (response.status === 204) return null;
    const data = await response.json().catch(() => ({}));
    if (!response.ok) {
        if (response.status === 401 && !options.anonymous) logout();
        throw new Error(data.message || 'The request could not be completed.');
    }
    return data;
}

async function loadProfile() {
    const profile = await api('/api/profile');
    const form = $('#profile-form');
    ['name', 'city', 'pets', 'allergies', 'rent', 'bedrooms', 'gender', 'photo'].forEach(key => {
        form.elements[key].value = profile[key] ?? '';
    });
    state.profilePhoto = profile.photo || null;
}

async function saveProfile(complete) {
    const form = $('#profile-form');
    const body = detailsFromForm(form, state.profilePhoto);
    body.isComplete = complete;
    try {
        const saved = await api('/api/profile', { method: 'PUT', body });
        state.profilePhoto = saved.photo || null;
        toast(complete ? 'Your completed profile is now visible.' : 'Profile draft saved.');
    } catch (error) {
        toast(error.message, true);
    }
}

async function loadSearch() {
    const params = new URLSearchParams();
    new FormData($('#filter-form')).forEach((value, key) => { if (String(value).trim()) params.set(key, value); });
    const result = await api(`/api/search?${params}`);
    renderProfiles(result.profiles || []);
    renderPosts(result.posts || [], '#post-results', true);
}

function renderProfiles(items) {
    const container = $('#profile-results');
    if (!items.length) {
        container.innerHTML = emptyState('No matching roommates found. Clear or adjust your filters.');
        return;
    }
    container.innerHTML = items.map(item => {
        const p = item.profile;
        return `<article class="result-card">
            ${photoMarkup(p.photo, p.name)}
            <div class="result-body">
                <div><span class="badge">${item.compatibilityScore}% match</span></div>
                <h3>${escapeHtml(p.name)}</h3>
                <div class="result-meta">
                    <span>${escapeHtml(p.city)} · $${number(p.rent)}/month · ${number(p.bedrooms)} bedroom(s)</span>
                    <span>Pets: ${escapeHtml(p.pets)} · Allergies: ${escapeHtml(p.allergies)}</span>
                    <span>Gender preference: ${escapeHtml(p.gender)}</span>
                </div>
                <div class="card-actions">
                    <button class="primary" onclick="requestMatch('${attr(p.userId)}')">Request match</button>
                    <button class="ghost" onclick="openReport('${attr(p.userId)}', '')">Report</button>
                </div>
            </div>
        </article>`;
    }).join('');
}

async function requestMatch(receiverId) {
    try {
        await api('/api/matches', { method: 'POST', body: { receiverId } });
        toast('Match request sent.');
    } catch (error) {
        toast(error.message, true);
    }
}

async function loadPosts() {
    const posts = await api('/api/posts');
    renderPosts(posts, '#all-posts', false);
}

function renderPosts(items, selector, wrapped) {
    const container = $(selector);
    if (!items.length) {
        container.innerHTML = emptyState('No housing posts found.');
        return;
    }
    container.innerHTML = items.map(item => {
        const p = wrapped ? item.post : item;
        const score = wrapped ? `<span class="badge">${item.compatibilityScore}% match</span>` : '';
        const own = p.authorId === state.uid;
        return `<article class="result-card">
            ${photoMarkup(p.photo, p.name)}
            <div class="result-body">
                ${score}<h3>${escapeHtml(p.name)}</h3>
                <div class="result-meta">
                    <span>${escapeHtml(p.city)} · $${number(p.rent)}/month · ${number(p.bedrooms)} bedroom(s)</span>
                    <span>Pets: ${escapeHtml(p.pets)} · Allergies: ${escapeHtml(p.allergies)}</span>
                    <span>Gender preference: ${escapeHtml(p.gender)}</span>
                </div>
                <div class="card-actions">
                    ${own ? `<button class="danger" onclick="deletePost('${attr(p.id)}')">Delete</button>` : `<button class="primary" onclick="requestMatch('${attr(p.authorId)}')">Request match</button><button class="ghost" onclick="openReport('${attr(p.authorId)}', '')">Report</button>`}
                </div>
            </div>
        </article>`;
    }).join('');
}

async function createPost(event) {
    event.preventDefault();
    const form = event.currentTarget;
    try {
        await api('/api/posts', { method: 'POST', body: detailsFromForm(form, state.postPhoto) });
        form.reset();
        state.postPhoto = null;
        form.classList.add('hidden');
        toast('Housing post published.');
        await loadPosts();
    } catch (error) {
        toast(error.message, true);
    }
}

async function deletePost(postId) {
    if (!confirm('Delete this housing post? This cannot be undone.')) return;
    try {
        await api(`/api/posts/${encodeURIComponent(postId)}`, { method: 'DELETE' });
        toast('Housing post deleted.');
        await loadPosts();
    } catch (error) {
        toast(error.message, true);
    }
}

async function loadMatches() {
    state.matches = await api('/api/matches');
    const container = $('#match-list');
    if (!state.matches.length) {
        container.innerHTML = emptyState('You do not have any match requests yet.');
        return;
    }
    container.innerHTML = state.matches.map(match => {
        const incoming = match.receiverId === state.uid;
        const other = incoming ? match.senderId : match.receiverId;
        const actions = incoming && match.status === 'PENDING'
            ? `<button class="primary" onclick="respondMatch('${attr(match.id)}','ACCEPTED')">Accept</button><button class="ghost" onclick="respondMatch('${attr(match.id)}','DECLINED')">Decline</button>`
            : match.status === 'ACCEPTED'
                ? `<button class="primary" onclick="openConversation('${attr(match.id)}')">Message</button><button class="ghost" onclick="openReport('${attr(other)}','${attr(match.id)}')">Report</button>`
                : '';
        return `<article class="match-row"><div><strong>${incoming ? 'Incoming' : 'Outgoing'} request</strong><p>Student ID: ${escapeHtml(other)} · <span class="badge">${escapeHtml(match.status)}</span></p></div><div class="card-actions">${actions}</div></article>`;
    }).join('');
}

async function respondMatch(matchId, status) {
    try {
        await api(`/api/matches/${encodeURIComponent(matchId)}`, { method: 'PATCH', body: { status } });
        toast(`Match ${status.toLowerCase()}.`);
        await loadMatches();
    } catch (error) {
        toast(error.message, true);
    }
}

async function loadConversations() {
    state.matches = await api('/api/matches');
    const accepted = state.matches.filter(match => match.status === 'ACCEPTED');
    const list = $('#conversation-list');
    if (!accepted.length) {
        list.innerHTML = '<p class="muted">No accepted matches yet.</p>';
        resetChat();
        return;
    }
    list.innerHTML = accepted.map(match => {
        const other = match.senderId === state.uid ? match.receiverId : match.senderId;
        return `<button class="conversation-button ${state.activeMatch?.id === match.id ? 'active' : ''}" onclick="openConversation('${attr(match.id)}')"><strong>Verified student</strong><br><span class="muted">${escapeHtml(other)}</span></button>`;
    }).join('');
    if (state.activeMatch && accepted.some(match => match.id === state.activeMatch.id)) await selectConversation(state.activeMatch.id);
}

async function openConversation(matchId) {
    await navigate('messages');
    await selectConversation(matchId);
}

async function selectConversation(matchId) {
    const match = state.matches.find(item => item.id === matchId);
    if (!match) return;
    state.activeMatch = match;
    const other = match.senderId === state.uid ? match.receiverId : match.senderId;
    $('#chat-heading').innerHTML = `Conversation with verified student <button class="ghost" onclick="openReport('${attr(other)}','${attr(match.id)}')">Report</button>`;
    $('#message-input').disabled = false;
    $('#message-form button').disabled = false;
    $$('.conversation-button').forEach(button => button.classList.toggle('active', button.getAttribute('onclick')?.includes(matchId)));
    await loadMessages();
}

async function loadMessages() {
    if (!state.activeMatch) return;
    const messages = await api(`/api/messages?matchId=${encodeURIComponent(state.activeMatch.id)}`);
    const container = $('#message-list');
    container.innerHTML = messages.length ? messages.map(message =>
        `<div class="bubble ${message.senderId === state.uid ? 'mine' : ''}">${escapeHtml(message.content)}<time>${formatTime(message.sentAt)}</time></div>`
    ).join('') : '<p class="muted">No messages yet. Say hello!</p>';
    container.scrollTop = container.scrollHeight;
}

async function sendMessage(event) {
    event.preventDefault();
    const input = $('#message-input');
    if (!state.activeMatch || !input.value.trim()) return;
    try {
        await api('/api/messages', { method: 'POST', body: { matchRequestId: state.activeMatch.id, content: input.value } });
        input.value = '';
        await loadMessages();
    } catch (error) {
        toast(error.message, true);
    }
}

function resetChat() {
    state.activeMatch = null;
    $('#chat-heading').textContent = 'Select a conversation';
    $('#message-list').innerHTML = '';
    $('#message-input').disabled = true;
    $('#message-form button').disabled = true;
}

function openReport(targetUserId, matchRequestId) {
    state.reportTarget = targetUserId;
    state.reportMatch = matchRequestId || null;
    $('#report-reason').value = '';
    $('#report-dialog').showModal();
}

async function submitReport(event) {
    event.preventDefault();
    try {
        await api('/api/reports', { method: 'POST', body: {
            targetUserId: state.reportTarget,
            matchRequestId: state.reportMatch,
            reason: $('#report-reason').value
        }});
        $('#report-dialog').close();
        toast('Your safety report was submitted.');
    } catch (error) {
        toast(error.message, true);
    }
}

function detailsFromForm(form, uploadedPhoto) {
    const data = Object.fromEntries(new FormData(form));
    return {
        name: clean(data.name), city: clean(data.city), pets: clean(data.pets),
        allergies: clean(data.allergies),
        rent: numberOrNull(data.rent), bedrooms: numberOrNull(data.bedrooms),
        gender: clean(data.gender), photo: uploadedPhoto || clean(data.photo)
    };
}

async function imageData(file) {
    if (!file) return null;
    if (!file.type.startsWith('image/')) { toast('Choose a valid image file.', true); return null; }
    const bitmap = await createImageBitmap(file);
    const scale = Math.min(1, 900 / Math.max(bitmap.width, bitmap.height));
    const canvas = document.createElement('canvas');
    canvas.width = Math.max(1, Math.round(bitmap.width * scale));
    canvas.height = Math.max(1, Math.round(bitmap.height * scale));
    canvas.getContext('2d').drawImage(bitmap, 0, 0, canvas.width, canvas.height);
    bitmap.close();
    const data = canvas.toDataURL('image/jpeg', .72);
    if (data.length > 700000) {
        toast('The compressed photo is still too large. Choose a smaller image.', true);
        return null;
    }
    toast('Photo ready to save.');
    return data;
}

function photoMarkup(source, alt) {
    const safe = safeImage(source);
    return safe ? `<img src="${attr(safe)}" alt="${attr(alt || 'Housing photo')}" loading="lazy">`
        : '<div style="height:200px;display:grid;place-items:center;background:#e5f4ef;color:#1b5e50;font-weight:900">NO PHOTO</div>';
}

function safeImage(source) {
    if (!source) return null;
    return /^(https:\/\/|data:image\/(jpeg|png|webp);base64,)/i.test(source) ? source : null;
}

function toast(message, error = false) {
    const element = $('#toast');
    element.textContent = message;
    element.classList.toggle('error', error);
    element.classList.add('show');
    clearTimeout(toast.timer);
    toast.timer = setTimeout(() => element.classList.remove('show'), 4000);
}

function emptyState(message) { return `<div class="empty">${escapeHtml(message)}</div>`; }
function clean(value) { return value == null ? '' : String(value).trim(); }
function numberOrNull(value) { return value === '' || value == null ? null : Number.parseInt(value, 10); }
function number(value) { return Number.isFinite(Number(value)) ? Number(value).toLocaleString() : 'N/A'; }
function formatTime(value) { const date = new Date(value); return Number.isNaN(date.getTime()) ? '' : date.toLocaleString(); }
function escapeHtml(value) { return String(value ?? '').replace(/[&<>'"]/g, char => ({'&':'&amp;','<':'&lt;','>':'&gt;',"'":'&#39;','"':'&quot;'}[char])); }
function attr(value) { return escapeHtml(value).replace(/`/g, '&#96;'); }

window.requestMatch = requestMatch;
window.deletePost = deletePost;
window.respondMatch = respondMatch;
window.openConversation = openConversation;
window.openReport = openReport;
