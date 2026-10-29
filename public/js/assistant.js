const CareAssistant = {
    render(container) {
        const isStaff = ['admin', 'staff'].includes(App.currentUser?.role);
        container.innerHTML = `
            <section class="card" style="max-width: 850px; margin: 0 auto;">
                <div class="card-header"><h3 class="card-title">CareFlow Assistant</h3></div>
                <p>${isStaff ? 'Ask about CareFlow services or use the live admin tools below. Booking changes require your confirmation; patient removal is handled as clinical discharge.' : 'Ask about registration, appointments, and CareFlow services. It cannot assess symptoms, diagnose, assign priority, or book for you.'}</p>
                ${isStaff ? `<div style="display:flex;gap:10px;flex-wrap:wrap;margin:16px 0;">
                    <button type="button" class="btn btn-primary" id="assistant-today">Today's appointments</button>
                    <button type="button" class="btn btn-outline" id="assistant-manage-bookings">Manage bookings</button>
                    <button type="button" class="btn btn-outline" id="assistant-book-patient">Book for patient</button>
                    <button type="button" class="btn btn-outline" id="assistant-patients">Patient records / discharge</button>
                </div>` : ''}
                <div id="assistant-messages" aria-live="polite" style="min-height:180px; max-height:420px; overflow:auto; padding:12px; border:1px solid var(--border-card); border-radius:12px; margin:18px 0;"></div>
                <div style="display:flex;gap:8px;flex-wrap:wrap;margin-bottom:12px;">
                    <button type="button" class="btn btn-outline assistant-suggest" data-q="How do I book an appointment?">How to book?</button>
                    <button type="button" class="btn btn-outline assistant-suggest" data-q="How can I see my appointments?">View appointments</button>
                    <button type="button" class="btn btn-outline assistant-suggest" data-q="What can the assistant help with?">Assistant capabilities</button>
                </div>
                <form id="assistant-form" style="display:flex; gap:12px; flex-wrap:wrap;">
                    <label for="assistant-question" class="sr-only">Your question</label>
                    <input id="assistant-question" maxlength="1000" required placeholder="Ask a CareFlow question" style="flex:1; min-width:220px;">
                    <button class="btn btn-primary" type="submit">Ask</button>
                </form>
                <small>Answers use approved CareFlow information. For clinical concerns, contact a qualified clinician.</small>
            </section>`;
        const messages = container.querySelector('#assistant-messages');
        const addMessage = (label, value) => {
            const row = document.createElement('p');
            const title = document.createElement('strong');
            title.textContent = `${label}: `;
            const text = document.createElement('span');
            text.textContent = value;
            row.append(title, text);
            messages.appendChild(row);
            messages.scrollTop = messages.scrollHeight;
            return row;
        };
        container.querySelectorAll('.assistant-suggest').forEach(button => button.addEventListener('click', () => {
            const input = container.querySelector('#assistant-question');
            input.value = button.dataset.q;
            input.focus();
        }));
        if (isStaff) {
            container.querySelector('#assistant-today').addEventListener('click', async () => {
                addMessage('CareFlow', 'Loading today’s appointment schedule…');
                try {
                    const response = await fetch('/api/assistant/admin/today');
                    const data = await response.json();
                    if (!response.ok) throw new Error(data.message || 'Could not load today’s appointments');
                    if (!data.appointments?.length) { addMessage('CareFlow', 'There are no appointments scheduled for today.'); return; }
                    addMessage('CareFlow', data.appointments.map(a => `${a.appointment_time} — ${a.patient_name || 'Patient'} with ${a.doctor_name || 'Doctor'} (${a.status})`).join('\n'));
                } catch (error) { addMessage('CareFlow', error.message || 'Could not load today’s appointments.'); }
            });
            container.querySelector('#assistant-manage-bookings').addEventListener('click', () => { window.location.hash = 'appointments'; });
            container.querySelector('#assistant-book-patient').addEventListener('click', () => { window.location.hash = 'book-appointment'; });
            container.querySelector('#assistant-patients').addEventListener('click', () => { window.location.hash = 'patients'; });
        }
        container.querySelector('#assistant-form').addEventListener('submit', async event => {
            event.preventDefault();
            const input = container.querySelector('#assistant-question');
            const question = input.value.trim();
            if (!question) return;
            addMessage('You', question);
            input.value = '';
            const submit = container.querySelector('#assistant-form button[type="submit"]');
            submit.disabled = true;
            submit.textContent = 'Searching…';
            try {
                const response = await fetch('/api/assistant/ask', {
                    method: 'POST', headers: { 'Content-Type': 'application/json' },
                    body: JSON.stringify({ question })
                });
                const data = await response.json();
                const row = addMessage('CareFlow', data.answer || data.message || 'The assistant is unavailable.');
                if (data.intent && data.intent !== 'FAQ_QUERY' && data.intent !== 'UNKNOWN') {
                    const intentInfo = document.createElement('small');
                    intentInfo.textContent = `Detected: ${data.intent.replaceAll('_', ' ')}${data.missingFields?.length ? ` · Still needed: ${data.missingFields.join(', ')}` : ''}`;
                    row.append(document.createElement('br'), intentInfo);
                    if (data.doctorOptions?.length) {
                        const options = document.createElement('div');
                        options.textContent = `Available doctor records: ${data.doctorOptions.map(d => `${d.name} — ${d.specialty}`).join('; ')}`;
                        row.append(document.createElement('br'), options);
                    }
                    if (data.intent === 'PREPARE_BOOKING') {
                        const continueButton = document.createElement('button');
                        continueButton.type = 'button'; continueButton.className = 'btn btn-outline';
                        continueButton.textContent = 'Continue to booking form';
                        continueButton.addEventListener('click', () => {
                            sessionStorage.setItem('careflowBookingPreferences', JSON.stringify(data.preferences || {}));
                            window.location.hash = 'book-appointment';
                        });
                        row.append(document.createElement('br'), continueButton);
                    }
                    if (data.intent === 'CHECK_AVAILABILITY' && data.missingFields?.includes('clinic schedule configuration')) {
                        const notice = document.createElement('small');
                        notice.textContent = 'No clinic schedule is configured, so the assistant cannot confirm or suggest an open slot.';
                        row.append(document.createElement('br'), notice);
                    }
                }
                if (data.sources?.length) {
                    const citations = document.createElement('small');
                    citations.textContent = `Sources: ${data.sources.map(source => `${source.title} (${source.id})${source.demoContent ? ' — demo content' : ''}`).join('; ')}`;
                    row.append(document.createElement('br'), citations);
                }
            } catch (error) {
                addMessage('CareFlow', 'The assistant is unavailable. Please try again later.');
            } finally { submit.disabled = false; submit.textContent = 'Ask'; }
        });
    },

    async renderKnowledgeBase(container) {
        const escape = value => String(value ?? '').replace(/[&<>"']/g, ch => ({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[ch]));
        const load = async () => {
            container.innerHTML = '<section class="card"><h3>Loading FAQ records…</h3></section>';
            const response = await fetch('/api/assistant/admin/faqs?status=all');
            const data = await response.json();
            if (!response.ok) throw new Error(data.message || 'Could not load FAQ records');
            container.innerHTML = `<section class="card">
                <div class="card-header"><h3 class="card-title">Assistant FAQ Knowledge Base</h3>${data.demoApprovalEnabled ? '<button id="approve-all-demo" class="btn btn-primary">Approve all for local demo</button>' : ''}</div>
                <p>The supplied records are synthetic demo content, not verified clinic policy. Only approved entries are retrieved.</p>
                <div style="overflow-x:auto"><table class="data-table"><thead><tr><th>FAQ</th><th>Category</th><th>Source</th><th>Status</th><th>Action</th></tr></thead><tbody>
                ${data.faqs.map(f => `<tr><td><strong>${escape(f.title)}</strong><br><small>${escape(f.id)} · ${escape(f.question)}</small></td><td>${escape(f.category)}</td><td>${escape(f.source)}</td><td>${f.approved ? 'Approved' : 'Pending'}${f.demoContent ? ' · Demo' : ''}</td><td><button class="btn btn-sm ${f.approved ? 'btn-danger-sm' : 'btn-success-sm'}" data-faq-id="${escape(f.id)}" data-approved="${!f.approved}">${f.approved ? 'Revoke' : 'Approve'}</button></td></tr>`).join('')}
                </tbody></table></div></section>`;
            container.querySelectorAll('[data-faq-id]').forEach(button => button.addEventListener('click', async () => {
                const approved = button.dataset.approved === 'true';
                if (approved && !confirm('Approve this synthetic FAQ for local demonstration only? Verify clinic wording before production.')) return;
                const result = await fetch(`/api/assistant/admin/faqs/${encodeURIComponent(button.dataset.faqId)}/approval`, {
                    method: 'PUT', headers: {'Content-Type':'application/json'}, body: JSON.stringify({ approved })
                });
                if (!result.ok) { App.showToast('Could not update FAQ approval', 'error'); return; }
                App.showToast(approved ? 'FAQ approved' : 'FAQ approval revoked', 'success');
                load().catch(() => {});
            }));
            const bulk = container.querySelector('#approve-all-demo');
            if (bulk) bulk.addEventListener('click', async () => {
                if (!confirm('Approve all supplied synthetic FAQs for local demonstration? These are not verified clinic policies.')) return;
                const result = await fetch('/api/assistant/admin/faqs/approve-all-demo', { method: 'POST' });
                const body = await result.json();
                if (!result.ok) { App.showToast(body.message || 'Bulk approval failed', 'error'); return; }
                App.showToast(`${body.approvedCount} demo FAQ records approved`, 'success');
                load().catch(() => {});
            });
        };
        try { await load(); } catch (error) { container.innerHTML = `<section class="card"><p>${escape(error.message)}</p></section>`; }
    }
};