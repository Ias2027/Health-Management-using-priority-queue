const Dashboard = {
    async render(container) {
        container.innerHTML = '<div class="empty-state"><div class="empty-icon">⏳</div><p>Loading...</p></div>';
        
        try {
            const res = await fetch('/api/dashboard/stats');
            const data = await res.json();
            
            container.innerHTML = `
                <div class="stats-grid animate-fade-in">
                    <div class="stat-card" data-type="total">
                        <div class="stat-icon">🏥</div>
                        <div class="stat-value">${data.totalPatients || 0}</div>
                        <div class="stat-label">Total Patients</div>
                    </div>
                    <div class="stat-card" data-type="waiting">
                        <div class="stat-icon">⏳</div>
                        <div class="stat-value">${data.waiting || 0}</div>
                        <div class="stat-label">Waiting</div>
                    </div>
                    <div class="stat-card" data-type="treatment">
                        <div class="stat-icon">💊</div>
                        <div class="stat-value">${data.inTreatment || 0}</div>
                        <div class="stat-label">In Treatment</div>
                    </div>
                    <div class="stat-card" data-type="discharged">
                        <div class="stat-icon">✅</div>
                        <div class="stat-value">${data.discharged || 0}</div>
                        <div class="stat-label">Discharged</div>
                    </div>
                </div>
                
                <div class="card animate-fade-in" style="margin-top: 24px;">
                    <div class="card-header">
                        <h3 class="card-title">Recent Patients</h3>
                    </div>
                    ${data.recentPatients && data.recentPatients.length > 0 ? `
                        <table class="data-table">
                            <thead>
                                <tr>
                                    <th>Name</th>
                                    <th>Age</th>
                                    <th>Severity</th>
                                    <th>Priority</th>
                                    <th>Status</th>
                                    <th>Admitted</th>
                                </tr>
                            </thead>
                            <tbody>
                                ${data.recentPatients.map(p => `
                                    <tr>
                                        <td>${p.name}</td>
                                        <td>${p.age}</td>
                                        <td><span class="badge badge-${(p.severity||'').toLowerCase()}">${p.severity}</span></td>
                                        <td><strong>${p.priority_score}</strong></td>
                                        <td><span class="badge badge-${(p.status||'').toLowerCase() === 'waiting' ? 'waiting' : (p.status||'').toLowerCase() === 'in treatment' ? 'treatment' : 'discharged'}">${p.status}</span></td>
                                        <td>${new Date(p.admitted_at).toLocaleString('en-IN')}</td>
                                    </tr>
                                `).join('')}
                            </tbody>
                        </table>
                    ` : '<div class="empty-state"><div class="empty-icon">📋</div><p>No patients yet</p></div>'}
                </div>
            `;
        } catch (err) {
            container.innerHTML = '<div class="empty-state"><div class="empty-icon">❌</div><p>Failed to load dashboard</p></div>';
        }
    },
    
    async renderGuest(container) {
        container.innerHTML = '<div class="empty-state"><div class="empty-icon">⏳</div><p>Loading...</p></div>';
        
        try {
            const [posRes, apptRes] = await Promise.all([
                fetch('/api/patients/my-position'),
                fetch('/api/appointments/my')
            ]);
            const posData = await posRes.json();
            const apptData = await apptRes.json();
            
            const name = App.currentUser.name || 'Guest';
            
            container.innerHTML = `
                <div class="animate-fade-in">
                    <h2 style="font-size: 1.8rem; margin-bottom: 8px;">Welcome, ${name}! 👋</h2>
                    <p style="color: var(--text-muted); margin-bottom: 32px;">Manage your hospital visit from here</p>
                    
                    ${posData.patient ? `
                        <div class="card queue-card" style="margin-bottom: 24px; text-align: center;">
                            <div class="card-header" style="justify-content: center;">
                                <h3 class="card-title">Your Queue Position</h3>
                            </div>
                            <div class="queue-position">#${posData.position}</div>
                            <div class="queue-label">out of ${posData.totalWaiting} waiting patients</div>
                            <div style="margin-top: 16px;">
                                <span class="badge badge-${(posData.patient.severity||'').toLowerCase()}">${posData.patient.severity}</span>
                                <span style="margin-left: 8px; color: var(--text-muted);">Priority Score: ${posData.patient.priority_score}</span>
                            </div>
                        </div>
                    ` : `
                        <div class="card" style="margin-bottom: 24px; text-align: center; padding: 40px;">
                            <div class="empty-icon">📝</div>
                            <p style="margin-bottom: 16px;">You haven't registered as a patient yet</p>
                            <button class="btn btn-primary" onclick="window.location.hash='register'">Register Now</button>
                        </div>
                    `}
                    
                    <div class="stats-grid" style="grid-template-columns: repeat(2, 1fr);">
                        <div class="stat-card" style="cursor: pointer;" onclick="window.location.hash='register'">
                            <div class="stat-icon">📝</div>
                            <div class="stat-label" style="font-size: 1rem; text-transform: none;">Register as Patient</div>
                        </div>
                        <div class="stat-card" style="cursor: pointer;" onclick="window.location.hash='book-appointment'">
                            <div class="stat-icon">📅</div>
                            <div class="stat-label" style="font-size: 1rem; text-transform: none;">Book Appointment</div>
                        </div>
                    </div>
                    
                    ${apptData.appointments && apptData.appointments.length > 0 ? `
                        <div class="card" style="margin-top: 24px;">
                            <div class="card-header">
                                <h3 class="card-title">Your Appointments</h3>
                            </div>
                            <table class="data-table">
                                <thead><tr><th>Doctor</th><th>Specialization</th><th>Date</th><th>Time</th><th>Status</th></tr></thead>
                                <tbody>
                                    ${apptData.appointments.map(a => `
                                        <tr>
                                            <td>${a.doctor_name}</td>
                                            <td>${a.specialization}</td>
                                            <td>${new Date(a.appointment_date).toLocaleDateString('en-IN')}</td>
                                            <td>${a.appointment_time}</td>
                                            <td><span class="badge ${a.status === 'Completed' ? 'badge-completed' : a.status === 'Cancelled' ? 'badge-cancelled' : (a.status === 'Scheduled' || !a.status) ? 'badge-scheduled' : 'badge-waiting'}">${a.status || 'Scheduled'}</span></td>
                                        </tr>
                                    `).join('')}
                                </tbody>
                            </table>
                        </div>
                    ` : ''}
                </div>
            `;
        } catch (err) {
            container.innerHTML = '<div class="empty-state"><div class="empty-icon">❌</div><p>Failed to load dashboard</p></div>';
        }
    }
};
