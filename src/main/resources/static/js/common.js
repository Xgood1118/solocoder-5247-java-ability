const API_BASE = '/api';

async function apiGet(path) {
    const response = await fetch(API_BASE + path);
    if (!response.ok) {
        throw new Error(`HTTP ${response.status}: ${response.statusText}`);
    }
    return response.json();
}

async function apiPost(path, body) {
    const response = await fetch(API_BASE + path, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(body)
    });
    if (!response.ok) {
        const err = await response.json().catch(() => ({ message: '请求失败' }));
        throw new Error(err.message || `HTTP ${response.status}`);
    }
    return response.json();
}

function getQueryParam(name) {
    const params = new URLSearchParams(window.location.search);
    return params.get(name);
}

function getPathSegment(index) {
    const path = window.location.pathname.replace(/\/+$/, '');
    const parts = path.split('/');
    return parts[index] || null;
}

function showMessage(element, message, type) {
    element.textContent = message;
    element.className = 'form-message ' + type;
    setTimeout(() => {
        element.className = 'form-message';
    }, 3000);
}

const GRADE_COLORS = {
    'A': '#52c41a',
    'B': '#1890ff',
    'C': '#faad14',
    'D': '#f5222d'
};
