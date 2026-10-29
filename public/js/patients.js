const Patients = {
    async renderForm(container) {
        container.innerHTML = `
            <div class="card animate-fade-in" style="max-width: 800px; margin: 0 auto;">
                <div class="card-header">
                    <h3 class="card-title">Patient Registration</h3>
                </div>
                <form id="register-form">
                    <div class="form-grid">
                        <div class="form-group">
                            <label>Full Name</label>
                            <input type="text" id="reg-name" required value="${App.currentUser.name || ''}">
                        </div>
                        <div class="form-group">
                            <label>Age</label>
                            <input type="number" id="reg-age" required min="0" max="150">
                        </div>
                        <div class="form-group">
                            <label>Gender</label>
                            <select id="reg-gender" required>
                                <option value="" disabled selected>Select gender</option>
                                <option value="Male">Male</option>
                                <option value="Female">Female</option>
                                <option value="Other">Other</option>
                            </select>
                        </div>
                        <div class="form-group">
                            <label>Phone Number</label>
                            <input type="tel" id="reg-phone" required pattern="[6-9][0-9]{9}" placeholder="10 digit number">
                        </div>
                        <div class="form-group full-width">
                            <label>Condition Description</label>
                            <textarea id="reg-desc" required rows="3" placeholder="Briefly describe your symptoms..."></textarea>
                        </div>
                        <div class="form-group full-width triage-notice">
                            <strong>Clinical priority is assigned by hospital staff</strong>
                            <p>Please describe your symptoms accurately. Your condition will be reviewed by authorized clinical staff; patients cannot select or change their own severity level.</p>
                        </div>
                    </div>
                    <div style="margin-top: 24px; text-align: right;">
                        <button type="submit" class="btn btn-primary">Register Patient</button>
                    </div>
                </form>
            </div>
        `;
        
        // Handle submit
        document.getElementById('register-form').addEventListener('submit', async (e) => {
            e.preventDefault();
            const payload = {
                name: document.getElementById('reg-name').value,
                age: parseInt(document.getElementById('reg-age').value),
                gender: document.getElementById('reg-gender').value,
                phone: document.getElementById('reg-phone').value,
                conditionDescription: document.getElementById('reg-desc').value,
                // Severity is assessed by clinical staff after registration.
                severity: "Pending Review"
            };
            
            try {
                const res = await fetch('/api/patients', {
                    method: 'POST',
                    headers: { 'Content-Type': 'application/json' },
                    body: JSON.stringify(payload)
                });
                const data = await res.json();
                
                if (data.success) {
                    App.showToast(`Registration successful! Your queue position is #${data.queuePosition}`, 'success');
                    window.location.hash = 'my-queue';
                } else {
                    App.showToast(data.message || 'Registration failed', 'error');
                }
            } catch (err) {
                App.showToast('Server error', 'error');
            }
        });
    },
    
    async renderList(container) {
        container.innerHTML = '<div class="empty-state"><div class="empty-icon">⏳</div><p>Loading...</p></div>';
        
        try {
            const res = await fetch('/api/patients');
            const data = await res.json();
            
            let html = `
                <div class="card animate-fade-in">
                    <div class="card-header">
                        <h3 class="card-title">All Patients</h3>
                    </div>
                    ${data.patients && data.patients.length > 0 ? `
                        <div style="overflow-x: auto;">
                            <table class="data-table">
                                <thead>
                                    <tr>
                                        <th>ID</th>
                                        <th>Name</th>
                                        <th>Age</th>
                                        <th>Severity</th>
                                        <th>Priority Score</th>
                                        <th>Status</th>
                                        <th>Admitted At</th>
                                        <th>Actions</th>
                                    </tr>
                                </thead>
                                <tbody>
                                    ${data.patients.map(p => {
                                        const statBadge = (p.status||'').toLowerCase() === 'waiting' ? 'waiting' : (p.status||'').toLowerCase() === 'in treatment' ? 'treatment' : 'discharged';
                                        return `
                                        <tr>
                                            <td>${p.id}</td>
                                            <td>${p.name}</td>
                                            <td>${p.age}</td>
                                            <td><span class="badge badge-${(p.severity||'').toLowerCase()}">${p.severity}</span></td>
                                            <td><strong>${p.priority_score}</strong></td>
                                            <td><span class="badge badge-${statBadge}">${p.status}</span></td>
                                            <td>${new Date(p.admitted_at).toLocaleString('en-IN')}</td>
                                            <td>
                                                ${(p.severity === 'Pending Review') ? `<button class="btn btn-sm btn-primary" onclick="Patients.triagePatient(${p.id})">Assign priority</button>` : ''}
                                                ${(p.status === 'Waiting') ? `<button class="btn btn-sm btn-info" onclick="Patients.treatPatient(${p.id})">🏥 Treat</button>` : ''}
                                                ${(p.status !== 'Discharged') ? 
                                                    `<button class="btn btn-sm btn-ghost btn-discharge" data-id="${p.id}" data-name="${p.name}">Discharge</button>` 
                                                    : '-'}
                                            </td>
                                        </tr>
                                    `}).join('')}
                                </tbody>
                            </table>
                        </div>
                    ` : '<div class="empty-state"><div class="empty-icon">📋</div><p>No patients found</p></div>'}
                </div>
            `;
            container.innerHTML = html;
            
            // Attach discharge events
            container.querySelectorAll('.btn-discharge').forEach(btn => {
                btn.addEventListener('click', () => {
                    const id = btn.dataset.id;
                    const name = btn.dataset.name;
                    App.showModal('Confirm Discharge', `
                        <p>Are you sure you want to discharge patient <strong>${name}</strong>?</p>
                        <div style="margin-top: 24px; text-align: right;">
                            <button class="btn btn-ghost" id="modal-cancel-discharge">Cancel</button>
                            <button class="btn btn-success" id="modal-confirm-discharge">Discharge</button>
                        </div>
                    `);
                    
                    document.getElementById('modal-cancel-discharge').addEventListener('click', () => App.closeModal());
                    document.getElementById('modal-confirm-discharge').addEventListener('click', async () => {
                        try {
                            const res = await fetch(`/api/patients/${id}/discharge`, { method: 'PUT' });
                            const result = await res.json();
                            if(result.success) {
                                App.showToast('Patient discharged successfully', 'success');
                                App.closeModal();
                                this.renderList(container);
                            } else {
                                App.showToast(result.message || 'Error discharging', 'error');
                            }
                        } catch(e) {
                            App.showToast('Server error', 'error');
                        }
                    });
                });
            });
            
        } catch (err) {
            container.innerHTML = '<div class="empty-state"><div class="empty-icon">❌</div><p>Failed to load patients</p></div>';
        }
    },
    
    async renderMyQueue(container) {
        container.innerHTML = '<div class="empty-state"><div class="empty-icon">⏳</div><p>Loading...</p></div>';
        
        try {
            const res = await fetch('/api/patients/my-position');
            const data = await res.json();
            
            if (data.patient) {
                container.innerHTML = `
                    <div class="card queue-card animate-fade-in">
                        <h3 class="card-title">Your Queue Position</h3>
                        <div class="queue-position">#${data.position}</div>
                        <div class="queue-label">out of ${data.totalWaiting} waiting patients</div>
                        
                        <div style="margin-top: 32px; padding-top: 24px; border-top: 1px solid var(--border-card); display: flex; justify-content: center; gap: 24px;">
                            <div>
                                <div style="color: var(--text-muted); font-size: 0.85rem; margin-bottom: 4px;">Severity</div>
                                <span class="badge badge-${(data.patient.severity||'').toLowerCase()}">${data.patient.severity}</span>
                            </div>
                            <div>
                                <div style="color: var(--text-muted); font-size: 0.85rem; margin-bottom: 4px;">Priority Score</div>
                                <strong style="font-size: 1.1rem;">${data.patient.priority_score}</strong>
                            </div>
                            <div>
                                <div style="color: var(--text-muted); font-size: 0.85rem; margin-bottom: 4px;">Status</div>
                                <span class="badge badge-waiting">${data.patient.status}</span>
                            </div>
                        </div>
                    </div>
                `;
            } else {
                container.innerHTML = `
                    <div class="card animate-fade-in" style="text-align: center; padding: 60px 20px;">
                        <div class="empty-icon">📝</div>
                        <h3 style="font-size: 1.5rem; margin-bottom: 12px;">Not Registered</h3>
                        <p style="color: var(--text-muted); margin-bottom: 24px;">You need to register as a patient first to see your queue status.</p>
                        <button class="btn btn-primary" onclick="window.location.hash='register'">Register Now</button>
                    </div>
                `;
            }
        } catch (err) {
            container.innerHTML = '<div class="empty-state"><div class="empty-icon">❌</div><p>Failed to load queue position</p></div>';
        }
    },
    
    renderSearch(container) {
        container.innerHTML = `
            <div class="animate-fade-in">
                <div class="search-bar" style="margin-bottom: 24px;">
                    <span style="font-size: 1.2rem;">🔍</span>
                    <input type="text" id="patient-search-input" placeholder="Search patients by name or phone...">
                </div>
                <div id="search-results">
                    <div class="empty-state">
                        <div class="empty-icon">🔍</div>
                        <p>Type to search for patients</p>
                    </div>
                </div>
            </div>
        `;
        
        let debounceTimer;
        document.getElementById('patient-search-input').addEventListener('input', (e) => {
            const val = e.target.value.trim();
            clearTimeout(debounceTimer);
            
            if(!val) {
                document.getElementById('search-results').innerHTML = `
                    <div class="empty-state"><div class="empty-icon">🔍</div><p>Type to search for patients</p></div>
                `;
                return;
            }
            
            debounceTimer = setTimeout(async () => {
                const resultsContainer = document.getElementById('search-results');
                resultsContainer.innerHTML = '<div class="empty-state"><div class="empty-icon">⏳</div><p>Searching...</p></div>';
                
                try {
                    const res = await fetch(`/api/patients/search?q=${encodeURIComponent(val)}`);
                    const data = await res.json();
                    
                    if (data.patients && data.patients.length > 0) {
                        resultsContainer.innerHTML = `
                            <div class="card">
                                <table class="data-table">
                                    <thead><tr><th>Name</th><th>Phone</th><th>Severity</th><th>Status</th></tr></thead>
                                    <tbody>
                                        ${data.patients.map(p => {
                                            const statBadge = (p.status||'').toLowerCase() === 'waiting' ? 'waiting' : (p.status||'').toLowerCase() === 'in treatment' ? 'treatment' : 'discharged';
                                            return `
                                            <tr>
                                                <td><strong>${p.name}</strong></td>
                                                <td>${p.phone}</td>
                                                <td><span class="badge badge-${(p.severity||'').toLowerCase()}">${p.severity}</span></td>
                                                <td><span class="badge badge-${statBadge}">${p.status}</span></td>
                                            </tr>
                                        `}).join('')}
                                    </tbody>
                                </table>
                            </div>
                        `;
                    } else {
                        resultsContainer.innerHTML = `
                            <div class="empty-state"><div class="empty-icon">😔</div><p>No patients found matching "${val}"</p></div>
                        `;
                    }
                } catch(e) {
                    resultsContainer.innerHTML = '<div class="empty-state"><div class="empty-icon">❌</div><p>Search failed</p></div>';
                }
            }, 300);
        });
    },
    
    async triagePatient(id) {
        const severity = prompt('Clinical staff: assign severity (Critical, High, Medium, or Low).');
        if (!severity) return;
        const normalized = severity.trim().toLowerCase();
        const selected = { critical: 'Critical', high: 'High', medium: 'Medium', low: 'Low' }[normalized];
        if (!selected) return App.showToast('Choose Critical, High, Medium, or Low', 'error');
        try {
            const res = await fetch(`/api/patients/${id}/triage`, {
                method: 'PUT', headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify({ severity: selected })
            });
            const data = await res.json();
            if (!res.ok || !data.success) return App.showToast(data.message || 'Priority assignment failed', 'error');
            App.showToast('Clinical priority assigned', 'success');
            this.renderList(document.getElementById('content-area'));
        } catch (err) { App.showToast('Error assigning clinical priority', 'error'); }
    },

    async treatPatient(id) {
        if (!confirm('Move this patient to In Treatment?')) return;
        try {
            const res = await fetch(`/api/patients/${id}/treat`, { method: 'PUT' });
            const data = await res.json();
            if (data.success) {
                App.showToast('Patient moved to treatment', 'success');
                this.renderList(document.getElementById('content-area'));
            } else {
                App.showToast(data.message || 'Failed', 'error');
            }
        } catch (err) {
            App.showToast('Error updating patient', 'error');
        }
    }
};