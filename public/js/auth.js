const Auth = {
    init() {
        document.getElementById('btn-admin-login').addEventListener('click', () => this.adminLogin());
        document.getElementById('btn-send-otp').addEventListener('click', () => this.sendOtp());
        document.getElementById('btn-guest-login').addEventListener('click', () => this.guestLogin());
        document.getElementById('login-password').addEventListener('keypress', e => { if (e.key === 'Enter') this.adminLogin(); });
        document.getElementById('guest-otp').addEventListener('keypress', e => { if (e.key === 'Enter') this.guestLogin(); });
    },
    showError(message) {
        const el = document.getElementById('login-error');
        el.textContent = message;
        el.classList.remove('hidden');
    },
    async adminLogin() {
        const username = document.getElementById('login-username').value.trim();
        const password = document.getElementById('login-password').value;
        const btn = document.getElementById('btn-admin-login');
        if (!username || !password) return this.showError('Enter your admin username and password.');
        btn.disabled = true;
        try {
            const res = await fetch('/api/auth/login', { method: 'POST', headers: {'Content-Type':'application/json'}, body: JSON.stringify({username,password}) });
            const data = await res.json();
            if (data.success && ['admin', 'staff'].includes(data.user?.role)) {
                App.currentUser = data.user; App.showApp(); document.getElementById('login-error').classList.add('hidden');
            } else this.showError(data.message || 'Admin sign-in failed.');
        } catch(e) { this.showError('Could not reach the server. Please try again.'); }
        finally { btn.disabled = false; }
    },
    async sendOtp() {
        const name = document.getElementById('guest-name').value.trim();
        const phone = document.getElementById('guest-phone').value.trim();
        const btn = document.getElementById('btn-send-otp');
        if (!name) return this.showError('Enter your full name first.');
        if (!/^[6-9]\d{9}$/.test(phone)) return this.showError('Enter a valid 10-digit Indian mobile number.');
        btn.disabled = true;
        try {
            const res = await fetch('/api/auth/guest/send-otp', {method:'POST', headers:{'Content-Type':'application/json'}, body:JSON.stringify({name,phone})});
            const data = await res.json();
            if (data.success) {
                document.getElementById('login-error').classList.add('hidden');
                btn.textContent = 'Code sent';
                if (data.developmentCode) document.getElementById('guest-otp').value = data.developmentCode;
                App.showToast(data.message || 'Verification code generated.', 'success');
            } else this.showError(data.message || 'Could not generate verification code.');
        } catch(e) { this.showError('Could not reach the server. Please try again.'); }
        finally { btn.disabled = false; }
    },
    async guestLogin() {
        const name = document.getElementById('guest-name').value.trim();
        const phone = document.getElementById('guest-phone').value.trim();
        const otp = document.getElementById('guest-otp').value.trim();
        if (!name) return this.showError('Enter your full name.');
        if (!/^[6-9]\d{9}$/.test(phone)) return this.showError('Enter a valid 10-digit Indian mobile number.');
        if (!/^\d{6}$/.test(otp)) return this.showError('Enter the 6-digit verification code.');
        const btn = document.getElementById('btn-guest-login');
        btn.disabled = true;
        try {
            const res = await fetch('/api/auth/guest/verify-otp', {method:'POST', headers:{'Content-Type':'application/json'}, body:JSON.stringify({name,phone,otp})});
            const data = await res.json();
            if (data.success && data.user?.role === 'guest') {
                App.currentUser = data.user; App.showApp(); document.getElementById('login-error').classList.add('hidden');
            } else this.showError(data.message || 'Verification failed. Request a new code and try again.');
        } catch(e) { this.showError('Could not reach the server. Please try again.'); }
        finally { btn.disabled = false; }
    },
    async logout() {
        try { await fetch('/api/auth/logout', {method:'POST'}); } catch(e) {}
        App.currentUser = null; window.location.hash = ''; App.showLogin();
    }
};
window.addEventListener('DOMContentLoaded', () => Auth.init());