// Global state
const nativeFetch = window.fetch.bind(window);
window.fetch = async (input, init = {}) => {
    const method = (init.method || (input instanceof Request ? input.method : 'GET')).toUpperCase();
    const unsafe = !['GET', 'HEAD', 'OPTIONS', 'TRACE'].includes(method);
    if (!unsafe) return nativeFetch(input, init);
    let tokenCookie = document.cookie.split('; ').find(item => item.startsWith('XSRF-TOKEN='));
    if (!tokenCookie) {
        await nativeFetch('/api/auth/csrf');
        tokenCookie = document.cookie.split('; ').find(item => item.startsWith('XSRF-TOKEN='));
    }
    if (!tokenCookie) return nativeFetch(input, init);
    const headers = new Headers(init.headers || (input instanceof Request ? input.headers : undefined));
    headers.set('X-XSRF-TOKEN', decodeURIComponent(tokenCookie.substring('XSRF-TOKEN='.length)));
    return nativeFetch(input, { ...init, headers });
};

const App = {
    currentUser: null,
    currentPage: 'dashboard',
    
    // Initialize app
    async init() {
        try { await nativeFetch('/api/auth/csrf'); } catch (e) { /* backend reports auth status below */ }
        const hamburgerBtn = document.getElementById('hamburger-btn');
        if (hamburgerBtn) {
            hamburgerBtn.addEventListener('click', () => {
                document.querySelector('.sidebar').classList.toggle('open');
                hamburgerBtn.classList.toggle('active');
            });
        }
        
        // Check auth status
        try {
            const res = await fetch('/api/auth/status');
            const data = await res.json();
            
            if (data.loggedIn) {
                this.currentUser = data.user;
                this.showApp();
            } else {
                this.showLogin();
            }
        } catch (e) {
            this.showLogin(); // fallback on error
        }
        
        // Setup event listeners
        document.getElementById('btn-logout').addEventListener('click', () => Auth.logout());
        
        // Handle hash routing
        window.addEventListener('hashchange', () => this.handleRoute());
        
        // Update date
        this.updateDate();
    },
    
    showLogin() {
        document.getElementById('login-screen').classList.remove('hidden');
        document.getElementById('app-shell').classList.add('hidden');
    },
    
    showApp() {
        document.getElementById('login-screen').classList.add('hidden');
        document.getElementById('app-shell').classList.remove('hidden');
        this.setupNav();
        this.handleRoute();
        this.updateUserInfo();
    },
    
    setupNav() {
        const nav = document.getElementById('sidebar-nav');
        const isAdmin = this.currentUser.role === 'admin' || this.currentUser.role === 'staff';
        
        let items = [];
        if (isAdmin) {
            items = [
                { id: 'dashboard', icon: '📊', label: 'Dashboard' },
                { id: 'patients', icon: '👥', label: 'View Patients' },
                { id: 'doctors', icon: '🩺', label: 'Manage Doctors' },
                { id: 'appointments', icon: '📅', label: 'Appointments' },
                { id: 'book-appointment', icon: '➕', label: 'Book for Patient' },
                { id: 'search', icon: '🔍', label: 'Search Patient' },
                { id: 'knowledge-base', icon: '📚', label: 'Assistant FAQ Approval' },
                { id: 'assistant', icon: '✨', label: 'Care Assistant' }
            ];
        } else {
            items = [
                { id: 'guest-home', icon: '🏠', label: 'My Dashboard' },
                { id: 'register', icon: '📝', label: 'Register as Patient' },
                { id: 'my-queue', icon: '⏳', label: 'My Queue Status' },
                { id: 'book-appointment', icon: '📅', label: 'Book Appointment' },
                { id: 'my-appointments', icon: '🗓️', label: 'My Appointments' },
                { id: 'assistant', icon: '✨', label: 'Care Assistant' }
            ];
        }
        
        nav.innerHTML = items.map(item => 
            `<div class="nav-item" data-page="${item.id}">
                <span class="nav-icon">${item.icon}</span>
                <span class="nav-label">${item.label}</span>
            </div>`
        ).join('');
        
        // Click handlers
        nav.querySelectorAll('.nav-item').forEach(el => {
            el.addEventListener('click', () => {
                window.location.hash = el.dataset.page;
            });
        });
    },
    
    handleRoute() {
        // Close mobile sidebar on navigation
        const sidebar = document.querySelector('.sidebar');
        if (sidebar) sidebar.classList.remove('open');
        const hamburger = document.getElementById('hamburger-btn');
        if (hamburger) hamburger.classList.remove('active');
        
        const page = window.location.hash.slice(1) || (this.currentUser.role === 'admin' ? 'dashboard' : 'guest-home');
        this.currentPage = page;
        
        // Update active nav
        document.querySelectorAll('.nav-item').forEach(el => {
            el.classList.toggle('active', el.dataset.page === page);
        });
        
        // Route to page
        const content = document.getElementById('content-area');
        const title = document.getElementById('page-title');
        
        switch (page) {
            case 'dashboard':
                title.textContent = 'Dashboard';
                Dashboard.render(content);
                break;
            case 'patients':
                title.textContent = 'Patient Queue';
                Patients.renderList(content);
                break;
            case 'doctors':
                title.textContent = 'Manage Doctors';
                Doctors.render(content);
                break;
            case 'appointments':
                title.textContent = 'All Appointments';
                Appointments.renderAll(content);
                break;
            case 'search':
                title.textContent = 'Search Patient';
                Patients.renderSearch(content);
                break;
            case 'guest-home':
                title.textContent = 'Welcome';
                Dashboard.renderGuest(content);
                break;
            case 'register':
                title.textContent = 'Register as Patient';
                Patients.renderForm(content);
                break;
            case 'my-queue':
                title.textContent = 'My Queue Status';
                Patients.renderMyQueue(content);
                break;
            case 'book-appointment':
                title.textContent = 'Book Appointment';
                Appointments.renderBooking(content);
                break;
            case 'my-appointments':
                title.textContent = 'My Appointments';
                Appointments.renderMy(content);
                break;
            case 'assistant':
                title.textContent = 'Care Assistant';
                CareAssistant.render(content);
                break;
            case 'knowledge-base':
                title.textContent = 'Assistant FAQ Approval';
                CareAssistant.renderKnowledgeBase(content);
                break;
            default:
                title.textContent = 'Dashboard';
                if (this.currentUser.role === 'admin') Dashboard.render(content);
                else Dashboard.renderGuest(content);
        }
    },
    
    updateUserInfo() {
        const name = this.currentUser.fullName || this.currentUser.name || 'User';
        document.getElementById('user-name').textContent = name;
        document.getElementById('user-role').textContent = this.currentUser.role === 'admin' ? 'Administrator' : this.currentUser.role === 'staff' ? 'Staff' : 'Patient';
        document.getElementById('user-avatar').textContent = name.charAt(0).toUpperCase();
    },
    
    updateDate() {
        const dateEl = document.getElementById('current-date');
        const now = new Date();
        dateEl.textContent = now.toLocaleDateString('en-IN', { weekday: 'long', year: 'numeric', month: 'long', day: 'numeric' });
    },
    
    // Show toast notification
    showToast(message, type = 'info') {
        const container = document.getElementById('toast-container');
        const toast = document.createElement('div');
        toast.className = `toast toast-${type}`;
        
        let icon = 'ℹ️';
        if(type === 'success') icon = '✅';
        if(type === 'error') icon = '❌';
        
        toast.innerHTML = `<span style="font-size: 1.2rem;">${icon}</span> <span>${message}</span>`;
        container.appendChild(toast);
        setTimeout(() => { 
            toast.style.animation = 'fadeOut 0.3s ease forwards'; 
            setTimeout(() => toast.remove(), 300); 
        }, 3000);
    },
    
    // Show modal
    showModal(title, bodyHtml) {
        document.getElementById('modal-title').textContent = title;
        document.getElementById('modal-body').innerHTML = bodyHtml;
        document.getElementById('modal-overlay').classList.remove('hidden');
    },
    
    closeModal() {
        document.getElementById('modal-overlay').classList.add('hidden');
    }
};

// Close modal on overlay click or close button
document.getElementById('modal-overlay').addEventListener('click', (e) => {
    if (e.target.id === 'modal-overlay') App.closeModal();
});
document.getElementById('modal-close').addEventListener('click', () => App.closeModal());

// Init on load
window.addEventListener('DOMContentLoaded', () => App.init());