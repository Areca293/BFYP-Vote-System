'use strict';

const loginForm = document.querySelector('#admin-login');
const loginButton = loginForm.querySelector('button');
const loginError = document.querySelector('#login-error');

loginForm.addEventListener('submit', async event => {
    event.preventDefault();
    if (loginButton.disabled) return;
    loginButton.disabled = true;
    loginError.hidden = true;
    const data = new FormData(loginForm);
    try {
        const response = await fetch('/login', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ username: String(data.get('username')).trim(), mima: data.get('password'), level: '管理员' })
        });
        if (!response.ok) throw new Error('暂时无法登录，请检查服务状态');
        const result = await response.json();
        if (result.code !== '0') throw new Error(result.msg);
        localStorage.setItem('user', JSON.stringify(result.data));
        location.assign('/end/page/main_guanliyuan.html');
    } catch (error) {
        loginError.textContent = error.message || '登录失败，请重试';
        loginError.hidden = false;
    } finally {
        loginButton.disabled = false;
    }
});
