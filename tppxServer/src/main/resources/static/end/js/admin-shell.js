'use strict';

const links = Array.from(document.querySelectorAll('.dashboard-nav a'));
for (const link of links) {
    link.addEventListener('click', () => {
        for (const other of links) other.removeAttribute('aria-current');
        link.setAttribute('aria-current', 'page');
    });
}

const adminName = document.querySelector('#admin-name');
fetch('/getSession').then(response => response.json()).then(result => {
    adminName.textContent = result.data && result.data.username ? result.data.username : '';
}).catch(() => { adminName.textContent = ''; });

const logout = document.querySelector('#admin-logout');
logout.addEventListener('click', async () => {
    logout.disabled = true;
    try {
        const response = await fetch('/logout');
        if (!response.ok) throw new Error();
        localStorage.removeItem('user');
        location.assign('/end/page/login.html');
    } catch (error) {
        const feedback = document.querySelector('#shell-error');
        feedback.textContent = '退出失败，请重试';
        feedback.hidden = false;
        logout.disabled = false;
    }
});
