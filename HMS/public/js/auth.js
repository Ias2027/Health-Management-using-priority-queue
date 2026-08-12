const Auth = {
    init() {
        document.getElementById('btn-admin-login').addEventListener('click', () => this.adminLogin());
        document.getElementById('btn-guest-login').addEventListener('click', () => this.guestLogin());
        
        // Enter key support
        document.getElementById('login-password').addEventListener('keypress', (e) => {
            if (e.key === 'Enter') this.adminLogin();
        });
        document.getElementById('guest-name').addEventListener('keypress', (e) => {
            if (e.key === 'Enter') this.guestLogin();
        });
    },
    
    async adminLogin() {
        const username = document.getElementById('login-username').value.trim();
        const password = document.getElementById('login-password').value;
        const errorEl = document.getElementById('login-error');
        const btn = document.getElementById('btn-admin-login');
        
        if (!username || !password) {
            errorEl.textContent = 'Please enter username and password';
            errorEl.classList.remove('hidden');
            return;
        }
        
        btn.classList.add('btn-loading');
        btn.disabled = true;
        
        try {
            const res = await fetch('/api/auth/login', {
                method: 'POST',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify({ username, password })
            });
            const data = await res.json();
            
            if (data.success) {
                App.currentUser = data.user;
                App.showApp();
                errorEl.classList.add('hidden');
                document.getElementById('login-password').value = '';
            } else {
                errorEl.textContent = data.message || 'Invalid credentials';
                errorEl.classList.remove('hidden');
            }
        } catch (err) {
            errorEl.textContent = 'Server error. Please try again.';
            errorEl.classList.remove('hidden');
        } finally {
            btn.classList.remove('btn-loading');
            btn.disabled = false;
        }
    },
    
    async guestLogin() {
        const name = document.getElementById('guest-name').value.trim();
        const errorEl = document.getElementById('login-error');
        const btn = document.getElementById('btn-guest-login');
        
        if (!name) {
            errorEl.textContent = 'Please enter your name';
            errorEl.classList.remove('hidden');
            return;
        }
        
        btn.classList.add('btn-loading');
        btn.disabled = true;
        
        try {
            const res = await fetch('/api/auth/guest', {
                method: 'POST',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify({ name })
            });
            const data = await res.json();
            
            if (data.success) {
                App.currentUser = data.user;
                App.showApp();
                errorEl.classList.add('hidden');
                document.getElementById('guest-name').value = '';
            } else {
                errorEl.textContent = data.message || 'Error logging in as guest';
                errorEl.classList.remove('hidden');
            }
        } catch (err) {
            errorEl.textContent = 'Server error. Please try again.';
            errorEl.classList.remove('hidden');
        } finally {
            btn.classList.remove('btn-loading');
            btn.disabled = false;
        }
    },
    
    async logout() {
        try {
            await fetch('/api/auth/logout', { method: 'POST' });
        } catch(e) {}
        App.currentUser = null;
        window.location.hash = '';
        App.showLogin();
    }
};

// Init auth listeners
window.addEventListener('DOMContentLoaded', () => Auth.init());
