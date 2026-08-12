const Doctors = {
    async render(container) {
        container.innerHTML = '<div class="empty-state"><div class="empty-icon">⏳</div><p>Loading...</p></div>';
        
        try {
            const res = await fetch('/api/doctors');
            const data = await res.json();
            
            let html = `
                <div class="card animate-fade-in">
                    <div class="card-header">
                        <h3 class="card-title">Doctor Directory</h3>
                        <button class="btn btn-primary btn-sm" id="btn-add-doctor">
                            <span>➕</span> Add Doctor
                        </button>
                    </div>
                    ${data.doctors && data.doctors.length > 0 ? `
                        <div style="overflow-x: auto;">
                            <table class="data-table">
                                <thead>
                                    <tr>
                                        <th>Name</th>
                                        <th>Specialization</th>
                                        <th>Experience</th>
                                        <th>Status</th>
                                        <th>Actions</th>
                                    </tr>
                                </thead>
                                <tbody>
                                    ${data.doctors.map(d => `
                                        <tr>
                                            <td><strong>${d.name}</strong></td>
                                            <td>${d.specialization}</td>
                                            <td>${d.experience_years} years</td>
                                            <td><span class="badge badge-${(d.status||'available').toLowerCase() === 'available' ? 'active' : 'inactive'}">${d.status || 'Available'}</span></td>
                                            <td>
                                                <button class="btn btn-sm btn-ghost btn-edit-doc" data-id="${d.id}" data-doc='${JSON.stringify(d).replace(/'/g, "&#39;")}'>Edit</button>
                                                <button class="btn btn-sm btn-ghost btn-del-doc" data-id="${d.id}" data-name="${d.name}" style="color: var(--danger)">Delete</button>
                                            </td>
                                        </tr>
                                    `).join('')}
                                </tbody>
                            </table>
                        </div>
                    ` : '<div class="empty-state"><div class="empty-icon">🩺</div><p>No doctors found</p></div>'}
                </div>
            `;
            container.innerHTML = html;
            
            // Add bindings
            document.getElementById('btn-add-doctor').addEventListener('click', () => this.showDoctorModal());
            
            container.querySelectorAll('.btn-edit-doc').forEach(btn => {
                btn.addEventListener('click', () => {
                    const doc = JSON.parse(btn.dataset.doc);
                    this.showDoctorModal(doc);
                });
            });
            
            container.querySelectorAll('.btn-del-doc').forEach(btn => {
                btn.addEventListener('click', () => {
                    const id = btn.dataset.id;
                    const name = btn.dataset.name;
                    App.showModal('Delete Doctor', `
                        <p>Are you sure you want to remove Dr. <strong>${name}</strong> from the system?</p>
                        <div style="margin-top: 24px; text-align: right;">
                            <button class="btn btn-ghost" id="modal-cancel-del">Cancel</button>
                            <button class="btn btn-danger" id="modal-confirm-del">Delete</button>
                        </div>
                    `);
                    
                    document.getElementById('modal-cancel-del').addEventListener('click', () => App.closeModal());
                    document.getElementById('modal-confirm-del').addEventListener('click', async () => {
                        try {
                            const res = await fetch(`/api/doctors/${id}`, { method: 'DELETE' });
                            const result = await res.json();
                            if(result.success) {
                                App.showToast('Doctor removed successfully', 'success');
                                App.closeModal();
                                this.render(container);
                            } else {
                                App.showToast(result.message || 'Error deleting', 'error');
                            }
                        } catch(e) {
                            App.showToast('Server error', 'error');
                        }
                    });
                });
            });
            
        } catch (err) {
            container.innerHTML = '<div class="empty-state"><div class="empty-icon">❌</div><p>Failed to load doctors</p></div>';
        }
    },
    
    showDoctorModal(doctor = null) {
        const isEdit = !!doctor;
        const title = isEdit ? 'Edit Doctor' : 'Add New Doctor';
        
        App.showModal(title, `
            <form id="doctor-form">
                <div class="form-group">
                    <label>Doctor Name (include prefix e.g., Dr.)</label>
                    <input type="text" id="doc-name" required value="${isEdit ? doctor.name : ''}">
                </div>
                <div class="form-group">
                    <label>Specialization</label>
                    <input type="text" id="doc-spec" required value="${isEdit ? doctor.specialization : ''}">
                </div>
                <div class="form-group">
                    <label>Years of Experience</label>
                    <input type="number" id="doc-exp" required min="0" value="${isEdit ? doctor.experience_years : ''}">
                </div>
                ${isEdit ? `
                <div class="form-group">
                    <label>Status</label>
                    <select id="doc-status">
                        <option value="Available" ${doctor.status === 'Available' ? 'selected' : ''}>Available</option>
                        <option value="Unavailable" ${doctor.status === 'Unavailable' ? 'selected' : ''}>Unavailable</option>
                    </select>
                </div>
                ` : ''}
                <div style="margin-top: 24px; text-align: right;">
                    <button type="button" class="btn btn-ghost" onclick="App.closeModal()">Cancel</button>
                    <button type="submit" class="btn btn-primary">${isEdit ? 'Save Changes' : 'Add Doctor'}</button>
                </div>
            </form>
        `);
        
        document.getElementById('doctor-form').addEventListener('submit', async (e) => {
            e.preventDefault();
            
            const payload = {
                name: document.getElementById('doc-name').value,
                specialization: document.getElementById('doc-spec').value,
                experienceYears: parseInt(document.getElementById('doc-exp').value)
            };
            if(isEdit) {
                payload.status = document.getElementById('doc-status').value;
            }
            
            const url = isEdit ? `/api/doctors/${doctor.id}` : '/api/doctors';
            const method = isEdit ? 'PUT' : 'POST';
            
            try {
                const res = await fetch(url, {
                    method: method,
                    headers: { 'Content-Type': 'application/json' },
                    body: JSON.stringify(payload)
                });
                const result = await res.json();
                
                if (result.success) {
                    App.showToast(isEdit ? 'Doctor updated!' : 'Doctor added successfully!', 'success');
                    App.closeModal();
                    this.render(document.getElementById('content-area'));
                } else {
                    App.showToast(result.message || 'Error saving doctor', 'error');
                }
            } catch(err) {
                App.showToast('Server error', 'error');
            }
        });
    }
};
