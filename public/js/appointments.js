const Appointments = {
    async renderBooking(container) {
        container.innerHTML = '<div class="empty-state"><div class="empty-icon">⏳</div><p>Loading...</p></div>';
        
        try {
            const staffBooking = ['admin', 'staff'].includes(App.currentUser?.role);
            let bookingPreferences = {};
            if (!staffBooking) {
                try { bookingPreferences = JSON.parse(sessionStorage.getItem('careflowBookingPreferences') || '{}'); } catch (_) { bookingPreferences = {}; }
            }
            let patientId = null;
            let patients = [];
            if (staffBooking) {
                const patientsResponse = await fetch('/api/patients');
                const patientsData = await patientsResponse.json();
                if (!patientsResponse.ok) throw new Error(patientsData.message || 'Could not load patient records');
                patients = patientsData.patients || [];
            } else {
                const profileRes = await fetch('/api/patients/my-profile');
                const profileData = await profileRes.json();
                if (!profileRes.ok || !profileData.patient) {
                    container.innerHTML = `
                        <div class="card animate-fade-in" style="text-align: center; padding: 60px 20px;">
                            <div class="empty-icon">⚠️</div>
                            <h3 style="font-size: 1.5rem; margin-bottom: 12px;">Registration Required</h3>
                            <p style="color: var(--text-muted); margin-bottom: 24px;">Register your patient profile before booking an appointment.</p>
                            <button class="btn btn-primary" onclick="window.location.hash='register'">Register Now</button>
                        </div>
                    `;
                    return;
                }
                patientId = profileData.patient.id;
            }

            if (!staffBooking && !patientId) {
                container.innerHTML = `
                    <div class="card animate-fade-in" style="text-align: center; padding: 60px 20px;">
                        <div class="empty-icon">⚠️</div>
                        <h3 style="font-size: 1.5rem; margin-bottom: 12px;">Registration Required</h3>
                        <p style="color: var(--text-muted); margin-bottom: 24px;">You must register as a patient before booking an appointment.</p>
                        <button class="btn btn-primary" onclick="window.location.hash='register'">Register Now</button>
                    </div>
                `;
                return;
            }
            
            // Fetch doctors
            const docRes = await fetch('/api/doctors');
            const docData = await docRes.json();
            
            if (!docData.doctors || docData.doctors.length === 0) {
                container.innerHTML = '<div class="empty-state"><div class="empty-icon">🩺</div><p>No doctors available for booking</p></div>';
                return;
            }
            
            const activeDoctors = docData.doctors.filter(d => d.status === 'Available');
            
            // Get today's date formatted for min date
            const today = new Date().toISOString().split('T')[0];
            
            container.innerHTML = `
                <div class="card animate-fade-in">
                    <div class="card-header">
                        <h3 class="card-title">Book an Appointment</h3>
                    </div>
                    ${!staffBooking && Object.keys(bookingPreferences).length ? `<p>Prepared details: ${this.escapeHtml([bookingPreferences.specialty, bookingPreferences.date, bookingPreferences.time].filter(Boolean).join(' · '))}. Review and confirm the doctor and slot below.</p>` : ''}
                    <form id="booking-form">
                        ${staffBooking ? `
                            <div class="form-group" style="margin-bottom:24px;">
                                <label for="booking-patient-mode">Patient</label>
                                <select id="booking-patient-mode"><option value="existing">Choose existing patient</option><option value="new">Register new patient and book</option></select>
                                <div id="existing-patient-fields" style="margin-top:12px;">
                                    <select id="book-patient-id" ${patients.length ? 'required' : 'disabled'}>
                                        <option value="" disabled selected>${patients.length ? 'Choose a patient' : 'No existing records'}</option>
                                        ${patients.map(p => `<option value="${p.id}">${this.escapeHtml(p.name)} — ${this.escapeHtml(p.phone)} · ${this.escapeHtml(p.status || '')} (ID ${p.id})</option>`).join('')}
                                    </select>
                                </div>
                                <div id="new-patient-fields" class="form-grid" style="display:none; margin-top:12px;">
                                    <div class="form-group"><label for="new-patient-name">Full name</label><input id="new-patient-name" maxlength="100" disabled></div>
                                    <div class="form-group"><label for="new-patient-phone">Mobile number</label><input id="new-patient-phone" inputmode="numeric" pattern="[6-9][0-9]{9}" maxlength="10" disabled></div>
                                    <div class="form-group"><label for="new-patient-age">Age</label><input id="new-patient-age" type="number" min="0" max="150" disabled></div>
                                    <div class="form-group"><label for="new-patient-gender">Gender</label><select id="new-patient-gender" disabled><option value="">Select</option><option>Male</option><option>Female</option><option>Other</option></select></div>
                                    <div class="form-group" style="grid-column:1/-1"><label for="new-patient-condition">Symptoms / reason (staff review required)</label><textarea id="new-patient-condition" maxlength="2000" disabled></textarea></div>
                                </div>
                            </div>
                        ` : ''}
                        <div style="margin-bottom: 24px;">
                            <label style="display: block; margin-bottom: 12px; color: var(--text-muted); font-weight: 500;">1. Select a Doctor</label>
                            <div class="doctor-grid" id="doctor-selection">
                                ${activeDoctors.map(d => `
                                    <div class="doctor-card" data-id="${d.id}" data-name="${this.escapeHtml(d.name)}">
                                        <div style="font-size: 2rem; margin-bottom: 8px;">👨‍⚕️</div>
                                        <div style="font-weight: 600; font-size: 1.1rem; margin-bottom: 4px;">${this.escapeHtml(d.name)}</div>
                                        <div style="color: var(--primary-light); font-size: 0.9rem; margin-bottom: 8px;">${this.escapeHtml(d.specialization)}</div>
                                        <div style="color: var(--text-muted); font-size: 0.8rem;">${d.experience_years} Years Experience</div>
                                    </div>
                                `).join('')}
                            </div>
                            <input type="hidden" id="book-doctor-id" required>
                            <input type="hidden" id="book-doctor-name">
                        </div>
                        
                        <div class="form-grid" style="margin-bottom: 24px; padding-top: 24px; border-top: 1px solid var(--border-card);">
                            <div class="form-group">
                                <label>2. Select Date</label>
                                <input type="date" id="book-date" min="${today}" value="${!staffBooking && bookingPreferences.date ? this.escapeHtml(bookingPreferences.date) : ''}" required>
                            </div>
                            <div class="form-group">
                                <label>3. Select Time</label>
                                <input type="time" id="book-time" value="${!staffBooking && bookingPreferences.time ? this.escapeHtml(bookingPreferences.time) : ''}" required>
                            </div>
                        </div>
                        
                        <div style="text-align: right;">
                            <button type="submit" class="btn btn-primary" style="padding: 12px 32px; font-size: 1rem;">Confirm Booking</button>
                        </div>
                    </form>
                </div>
            `;

            if (staffBooking) {
                const mode = document.getElementById('booking-patient-mode');
                const existingFields = document.getElementById('existing-patient-fields');
                const newFields = document.getElementById('new-patient-fields');
                const existingSelect = document.getElementById('book-patient-id');
                const newInputs = [...newFields.querySelectorAll('input,select,textarea')];
                mode.addEventListener('change', () => {
                    const isNew = mode.value === 'new';
                    existingFields.style.display = isNew ? 'none' : 'block';
                    newFields.style.display = isNew ? 'grid' : 'none';
                    existingSelect.disabled = isNew || patients.length === 0;
                    existingSelect.required = !isNew && patients.length > 0;
                    newInputs.forEach(input => { input.disabled = !isNew; input.required = isNew && input.id !== 'new-patient-condition'; });
                });
            }
            
            // Doctor selection logic
            const docCards = document.querySelectorAll('.doctor-card');
            docCards.forEach(card => {
                card.addEventListener('click', () => {
                    docCards.forEach(c => c.classList.remove('selected'));
                    card.classList.add('selected');
                    document.getElementById('book-doctor-id').value = card.dataset.id;
                    document.getElementById('book-doctor-name').value = card.dataset.name;
                });
            });
            
            // Submit logic
            document.getElementById('booking-form').addEventListener('submit', async (e) => {
                e.preventDefault();
                
                const doctorId = document.getElementById('book-doctor-id').value;
                if (!doctorId) {
                    App.showToast('Please select a doctor', 'error');
                    return;
                }
                
                const doctorName = document.getElementById('book-doctor-name').value;
                let selectedPatientId = staffBooking && document.getElementById('booking-patient-mode').value === 'existing'
                    ? document.getElementById('book-patient-id').value : patientId;
                let newlyRegisteredPatientName = null;
                if (staffBooking && document.getElementById('booking-patient-mode').value === 'new') {
                    const patientPayload = {
                        name: document.getElementById('new-patient-name').value.trim(),
                        phone: document.getElementById('new-patient-phone').value.trim(),
                        age: Number(document.getElementById('new-patient-age').value),
                        gender: document.getElementById('new-patient-gender').value,
                        conditionDescription: document.getElementById('new-patient-condition').value.trim(),
                        severity: 'Pending Review'
                    };
                    const registerResponse = await fetch('/api/patients', {
                        method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify(patientPayload)
                    });
                    const registerData = await registerResponse.json();
                    if (!registerResponse.ok || !registerData.success) {
                        App.showToast(registerData.message || 'Could not register patient. If this phone already exists, choose that patient from the existing list.', 'error');
                        return;
                    }
                    selectedPatientId = registerData.patient.id;
                    newlyRegisteredPatientName = patientPayload.name;
                }
                if (!selectedPatientId) {
                    App.showToast('Please select a patient', 'error');
                    return;
                }
                const date = document.getElementById('book-date').value;
                const time = document.getElementById('book-time').value;
                
                const payload = {
                    patientId: selectedPatientId,
                    doctorId: doctorId,
                    appointmentDate: date,
                    appointmentTime: time
                };
                
                try {
                    const res = await fetch('/api/appointments', {
                        method: 'POST',
                        headers: { 'Content-Type': 'application/json' },
                        body: JSON.stringify(payload)
                    });
                    const result = await res.json();
                    
                    if (result.success) {
                        if (!staffBooking) sessionStorage.removeItem('careflowBookingPreferences');
                        // Show BIG success message
                        const selectedPatient = staffBooking ? patients.find(p => String(p.id) === String(selectedPatientId)) : null;
                        const bookedPatientName = newlyRegisteredPatientName || selectedPatient?.name || '';
                        container.innerHTML = `
                            <div class="card booking-success animate-fade-in">
                                <div class="success-icon">✅</div>
                                <div class="success-message">Booking Successfully Done! 🎉</div>
                                <p style="color: var(--text-muted); font-size: 1.1rem; margin-bottom: 32px;">${staffBooking ? `Appointment for ${this.escapeHtml(bookedPatientName)} has been confirmed.` : 'Your appointment has been confirmed.'}</p>
                                
                                <div style="display: inline-block; text-align: left; background: var(--bg-darkest); padding: 24px; border-radius: 16px; border: 1px solid var(--border-glass);">
                                    <div style="margin-bottom: 12px;"><span style="color: var(--text-muted); width: 80px; display: inline-block;">Doctor:</span> <strong>${doctorName}</strong></div>
                                    <div style="margin-bottom: 12px;"><span style="color: var(--text-muted); width: 80px; display: inline-block;">Date:</span> <strong>${new Date(date).toLocaleDateString('en-IN')}</strong></div>
                                    <div><span style="color: var(--text-muted); width: 80px; display: inline-block;">Time:</span> <strong>${time}</strong></div>
                                </div>
                                
                                <div style="margin-top: 40px;">
                                    <button class="btn btn-outline" onclick="window.location.hash='my-appointments'">View My Appointments</button>
                                </div>
                            </div>
                        `;
                    } else {
                        App.showToast(result.message || 'Error booking appointment', 'error');
                    }
                } catch(err) {
                    App.showToast('Server error', 'error');
                }
            });
            
        } catch (err) {
            container.innerHTML = '<div class="empty-state"><div class="empty-icon">❌</div><p>Failed to load booking page</p></div>';
        }
    },

    escapeHtml(value) {
        return String(value ?? '').replace(/[&<>"']/g, char => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' })[char]);
    },
    
    async renderAll(container) {
        container.innerHTML = '<div class="empty-state"><div class="empty-icon">⏳</div><p>Loading...</p></div>';
        
        try {
            const res = await fetch('/api/appointments');
            const data = await res.json();
            
            container.innerHTML = `
                <div class="card animate-fade-in">
                    <div class="card-header">
                        <h3 class="card-title">All Appointments</h3>
                        <button class="btn btn-danger-sm" onclick="Appointments.clearAll()">Clear all appointments</button>
                    </div>
                    ${data.appointments && data.appointments.length > 0 ? `
                        <div style="overflow-x: auto;">
                            <table class="data-table">
                                <thead>
                                    <tr>
                                        <th>Patient</th>
                                        <th>Doctor</th>
                                        <th>Specialization</th>
                                        <th>Date</th>
                                        <th>Time</th>
                                        <th>Status</th>
                                        <th>Actions</th>
                                    </tr>
                                </thead>
                                <tbody>
                                    ${data.appointments.map(a => `
                                        <tr>
                                            <td><strong>${a.patient_name}</strong></td>
                                            <td>${a.doctor_name}</td>
                                            <td>${a.specialization}</td>
                                            <td>${new Date(a.appointment_date).toLocaleDateString('en-IN')}</td>
                                            <td>${a.appointment_time}</td>
                                            <td><span class="badge ${a.status === 'Completed' ? 'badge-completed' : a.status === 'Cancelled' ? 'badge-cancelled' : (a.status === 'Scheduled' || !a.status) ? 'badge-scheduled' : 'badge-waiting'}">${a.status || 'Scheduled'}</span></td>
                                            <td>
                                                ${(!a.status || a.status === 'Scheduled') ? `
                                                    <button class="btn btn-sm btn-success-sm" onclick="Appointments.completeAppointment(${a.id})">Complete</button>
                                                    <button class="btn btn-sm btn-danger-sm" onclick="Appointments.cancelAppointment(${a.id})">Cancel</button>
                                                ` : ''}
                                                <button class="btn btn-sm btn-danger-sm" onclick="Appointments.deleteAppointment(${a.id})">Delete</button>
                                            </td>
                                        </tr>
                                    `).join('')}
                                </tbody>
                            </table>
                        </div>
                    ` : '<div class="empty-state"><div class="empty-icon">📅</div><p>No appointments found</p></div>'}
                </div>
            `;
        } catch (err) {
            container.innerHTML = '<div class="empty-state"><div class="empty-icon">❌</div><p>Failed to load appointments</p></div>';
        }
    },
    
    async renderMy(container) {
        container.innerHTML = '<div class="empty-state"><div class="empty-icon">⏳</div><p>Loading...</p></div>';
        
        try {
            const res = await fetch('/api/appointments/my');
            const data = await res.json();
            
            container.innerHTML = `
                <div class="card animate-fade-in">
                    <div class="card-header">
                        <h3 class="card-title">My Appointments</h3>
                    </div>
                    ${data.appointments && data.appointments.length > 0 ? `
                        <div style="overflow-x: auto;">
                            <table class="data-table">
                                <thead>
                                    <tr>
                                        <th>Doctor</th>
                                        <th>Specialization</th>
                                        <th>Date</th>
                                        <th>Time</th>
                                        <th>Status</th>
                                    </tr>
                                </thead>
                                <tbody>
                                    ${data.appointments.map(a => `
                                        <tr>
                                            <td><strong>${a.doctor_name}</strong></td>
                                            <td>${a.specialization}</td>
                                            <td>${new Date(a.appointment_date).toLocaleDateString('en-IN')}</td>
                                            <td>${a.appointment_time}</td>
                                            <td><span class="badge ${a.status === 'Completed' ? 'badge-completed' : a.status === 'Cancelled' ? 'badge-cancelled' : (a.status === 'Scheduled' || !a.status) ? 'badge-scheduled' : 'badge-waiting'}">${a.status || 'Scheduled'}</span></td>
                                        </tr>
                                    `).join('')}
                                </tbody>
                            </table>
                        </div>
                    ` : `
                        <div class="empty-state">
                            <div class="empty-icon">🗓️</div>
                            <p style="margin-bottom: 16px;">You don't have any appointments</p>
                            <button class="btn btn-primary" onclick="window.location.hash='book-appointment'">Book Now</button>
                        </div>
                    `}
                </div>
            `;
        } catch (err) {
            container.innerHTML = '<div class="empty-state"><div class="empty-icon">❌</div><p>Failed to load appointments</p></div>';
        }
    },
    
    async completeAppointment(id) {
        if (!confirm('Mark this appointment as completed?')) return;
        try {
            const res = await fetch(`/api/appointments/${id}/complete`, { method: 'PUT' });
            const data = await res.json();
            if (data.success) {
                App.showToast('Appointment completed', 'success');
                this.renderAll(document.getElementById('content-area'));
            } else {
                App.showToast(data.message || 'Failed', 'error');
            }
        } catch (err) {
            App.showToast('Error updating appointment', 'error');
        }
    },

    async cancelAppointment(id) {
        if (!confirm('Cancel this appointment?')) return;
        try {
            const res = await fetch(`/api/appointments/${id}/cancel`, { method: 'PUT' });
            const data = await res.json();
            if (data.success) {
                App.showToast('Appointment cancelled', 'success');
                this.renderAll(document.getElementById('content-area'));
            } else {
                App.showToast(data.message || 'Failed', 'error');
            }
        } catch (err) {
            App.showToast('Error updating appointment', 'error');
        }
    },

    async deleteAppointment(id) {
        if (!confirm('Permanently delete this appointment record? This cannot be undone.')) return;
        try {
            const response = await fetch(`/api/appointments/${id}`, { method: 'DELETE' });
            const data = await response.json();
            if (!response.ok || !data.success) throw new Error(data.message || 'Could not delete appointment');
            App.showToast('Appointment deleted', 'success');
            this.renderAll(document.getElementById('content-area'));
        } catch (error) { App.showToast(error.message || 'Could not delete appointment', 'error'); }
    },

    async clearAll() {
        if (!confirm('Permanently delete ALL appointment records? Patient records will remain. This cannot be undone.')) return;
        try {
            const response = await fetch('/api/appointments', { method: 'DELETE' });
            const data = await response.json();
            if (!response.ok || !data.success) throw new Error(data.message || 'Could not clear appointments');
            App.showToast('All appointment records deleted', 'success');
            this.renderAll(document.getElementById('content-area'));
        } catch (error) { App.showToast(error.message || 'Could not clear appointments', 'error'); }
    }
};