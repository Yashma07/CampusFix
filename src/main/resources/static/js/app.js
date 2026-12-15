/**
 * CampusFix Frontend Scripts:
 * - Mobile sidebar toggle
 * - Live duplicate complaint detection (fetch /api/complaints/check-duplicates)
 * - Image upload preview
 * - Technical Insights tabs
 * - Confirmation dialogs
 */
document.addEventListener('DOMContentLoaded', () => {
    // 1. Mobile Sidebar Toggle
    const sidebarToggle = document.getElementById('sidebarToggle');
    const sidebar = document.getElementById('appSidebar');
    if (sidebarToggle && sidebar) {
        sidebarToggle.addEventListener('click', () => {
            sidebar.classList.toggle('open');
        });
    }

    // 2. Image Preview
    const imgInput = document.getElementById('imageFileInput');
    const previewBox = document.getElementById('imagePreviewBox');
    if (imgInput && previewBox) {
        imgInput.addEventListener('change', () => {
            const file = imgInput.files && imgInput.files[0];
            if (!file || !file.type.startsWith('image/')) {
                previewBox.style.display = 'none';
                return;
            }
            const reader = new FileReader();
            reader.onload = (e) => {
                previewBox.querySelector('img').src = e.target.result;
                previewBox.style.display = 'block';
            };
            reader.readAsDataURL(file);
        });
    }

    // 3. Live Duplicate Complaint Detection on Submit Page
    const submitForm = document.getElementById('complaintSubmitForm');
    const dupContainer = document.getElementById('duplicateAlertBox');
    if (submitForm && dupContainer) {
        let timer = null;
        const triggerCheck = () => {
            clearTimeout(timer);
            timer = setTimeout(async () => {
                const categoryId = submitForm.querySelector('[name="categoryId"]')?.value || '';
                const building = submitForm.querySelector('[name="building"]')?.value || '';
                const roomNumber = submitForm.querySelector('[name="roomNumber"]')?.value || '';
                const title = submitForm.querySelector('[name="title"]')?.value || '';
                const description = submitForm.querySelector('[name="description"]')?.value || '';

                if (!categoryId || !building || title.trim().length < 4) {
                    dupContainer.style.display = 'none';
                    return;
                }

                const params = new URLSearchParams({ categoryId, building, roomNumber, title, description });
                try {
                    const res = await fetch('/api/complaints/check-duplicates?' + params.toString());
                    if (!res.ok) return;
                    const matches = await res.json();
                    if (!Array.isArray(matches) || matches.length === 0) {
                        dupContainer.style.display = 'none';
                        return;
                    }
                    const listHtml = matches.map(m =>
                        `<li style="margin-bottom:0.35rem;">
                            <strong>${escapeHtml(m.ticketCode)}</strong> – ${escapeHtml(m.title)}
                            (${escapeHtml(m.building)} ${escapeHtml(m.roomNumber)}, <em>${escapeHtml(m.status)}</em>)
                            &bull; <strong>${m.similarityPercent}% match</strong> (${escapeHtml(m.reason)})
                        </li>`
                    ).join('');
                    dupContainer.innerHTML =
                        `<strong>Possible Duplicate Complaint(s) Detected:</strong>
                         <p style="margin:0.25rem 0 0.45rem;font-size:0.85rem;">An active maintenance ticket may already cover this issue. You may still submit if yours is separate.</p>
                         <ul style="margin:0;padding-left:1.2rem;font-size:0.85rem;">${listHtml}</ul>`;
                    dupContainer.style.display = 'block';
                } catch (err) {
                    // Fail silently if network unavailable
                }
            }, 400);
        };

        ['categoryId', 'building', 'roomNumber', 'title', 'description'].forEach((name) => {
            const el = submitForm.querySelector(`[name="${name}"]`);
            if (el) el.addEventListener('input', triggerCheck);
            if (el) el.addEventListener('change', triggerCheck);
        });
    }

    // 4. Technical Insights Tabs
    const tabBtns = document.querySelectorAll('.tab-btn[data-panel]');
    const panels = document.querySelectorAll('.insight-panel');
    if (tabBtns.length > 0) {
        tabBtns.forEach((btn) => {
            btn.addEventListener('click', () => {
                tabBtns.forEach((b) => b.classList.remove('active'));
                panels.forEach((p) => { p.style.display = 'none'; });
                btn.classList.add('active');
                const target = document.getElementById(btn.dataset.panel);
                if (target) target.style.display = 'block';
            });
        });
    }

    // 5. Confirmation prompts
    document.querySelectorAll('[data-confirm]').forEach((el) => {
        el.addEventListener('click', (e) => {
            if (!window.confirm(el.getAttribute('data-confirm'))) {
                e.preventDefault();
            }
        });
    });

    function escapeHtml(str) {
        return String(str ?? '')
            .replace(/&/g, '&amp;')
            .replace(/</g, '&lt;')
            .replace(/>/g, '&gt;')
            .replace(/"/g, '&quot;');
    }
});
