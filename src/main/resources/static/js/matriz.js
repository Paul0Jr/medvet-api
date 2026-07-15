// Global Configuration
const IS_STUDENT = document.querySelector('.grade-container') ? document.querySelector('.grade-container').getAttribute('data-is-student') === 'true' : false;

// Helper function for edit mode status
function isEditModeActive() {
    if (!document.getElementById('btn-toggle-edit-mode')) {
        return false;
    }
    return localStorage.getItem('matrizEditModeActive') === 'true';
}

// Semester Accordion Logic
function toggleSemester(header) {
    const accordion = header.parentElement;
    if (!accordion) return;
    const isOpen = accordion.classList.contains('open');

    if (isOpen) {
        accordion.classList.remove('open');
        header.setAttribute('aria-expanded', 'false');
    } else {
        accordion.classList.add('open');
        header.setAttribute('aria-expanded', 'true');
    }
}

// Student Progress Functions
let studentProgress = [];

async function fetchAndRenderStudentProgress() {
    try {
        const response = await fetch('/api/students/me/subjects');
        if (response.ok) {
            studentProgress = await response.json();
            renderProgressOnCards();
        }
    } catch (error) {
        console.error('Erro ao buscar o progresso do estudante:', error);
    }
}

function renderProgressOnCards() {
    // Reset de todos os cards
    document.querySelectorAll('.subject-card').forEach(card => {
        card.classList.remove('status-cursando', 'status-concluida');
        const badge = card.querySelector('.badge-progress-state');
        if (badge) badge.remove();
    });

    // Aplicar progresso atual
    studentProgress.forEach(item => {
        const card = document.getElementById('subject-' + item.subjectId) || document.querySelector(`.subject-card[data-id="${item.subjectId}"]`);
        if (card) {
            const header = card.querySelector('.subject-card-header');
            if (item.status === 'CURSANDO') {
                card.classList.add('status-cursando');
                const badge = document.createElement('span');
                badge.className = 'badge-progress-state badge-cursando';
                badge.textContent = 'Cursando';
                if (header) header.appendChild(badge);
            } else if (item.status === 'CONCLUIDA') {
                card.classList.add('status-concluida');
                const badge = document.createElement('span');
                badge.className = 'badge-progress-state badge-concluida';
                badge.innerHTML = '✓ Concluída';
                if (header) header.appendChild(badge);
            }
        }
    });
}

function renderStudentButtons(subjectId) {
    const buttonsArea = document.getElementById('student-buttons-area');
    if (!buttonsArea) return;
    buttonsArea.innerHTML = '';

    const progress = studentProgress.find(item => Number(item.subjectId) === Number(subjectId));

    if (progress) {
        if (progress.status === 'CURSANDO') {
            const infoLabel = document.createElement('span');
            infoLabel.className = 'student-status-info cursando';
            infoLabel.innerHTML = '🔵 Cursando no momento';
            buttonsArea.appendChild(infoLabel);
        } else if (progress.status === 'CONCLUIDA') {
            const infoLabel = document.createElement('span');
            infoLabel.className = 'student-status-info concluida';
            infoLabel.innerHTML = '🟢 Concluída';
            buttonsArea.appendChild(infoLabel);
        }
    }
}

// Modal Logic
const modal = document.getElementById('subject-modal');
let currentSubjectId = null;

function toggleEditMode(enable) {
    const viewMode = document.getElementById('modal-view-mode');
    const editMode = document.getElementById('modal-edit-mode');

    if (enable) {
        if (!editMode) return;
        const card = document.getElementById('subject-' + currentSubjectId) || document.querySelector(`.subject-card[data-id="${currentSubjectId}"]`);
        const dataContainer = card.querySelector('.subject-details-data');

        document.getElementById('edit-subject-id').value = currentSubjectId;
        document.getElementById('edit-subject-code').value = dataContainer.querySelector('.data-code').textContent;
        document.getElementById('edit-subject-name').value = dataContainer.querySelector('.data-name').textContent;
        document.getElementById('edit-subject-workload').value = dataContainer.querySelector('.data-workload').textContent;
        document.getElementById('edit-subject-credits').value = dataContainer.querySelector('.data-credits').textContent;

        const optative = dataContainer.querySelector('.data-optative').textContent === 'true';
        document.getElementById('edit-subject-optative').value = optative ? "true" : "false";

        const semester = dataContainer.querySelector('.data-semester').textContent;
        document.getElementById('edit-subject-semester').value = semester;

        if (viewMode) viewMode.style.display = 'none';
        editMode.style.display = 'flex';
    } else {
        if (viewMode) viewMode.style.display = 'flex';
        if (editMode) editMode.style.display = 'none';
    }
}

function openSubjectModal(card) {
    currentSubjectId = card.getAttribute('data-id') || card.id.replace('subject-', '');
    toggleEditMode(false);

    // Hide or show Edit button based on Edit Mode
    const editBtn = document.getElementById('btn-edit-subject');
    if (editBtn) {
        editBtn.style.display = isEditModeActive() ? '' : 'none';
    }

    const dataContainer = card.querySelector('.subject-details-data');

    // Extract data from the hidden element
    const code = dataContainer.querySelector('.data-code').textContent;
    const name = dataContainer.querySelector('.data-name').textContent;
    const workload = dataContainer.querySelector('.data-workload').textContent;
    const credits = dataContainer.querySelector('.data-credits').textContent;
    const optative = dataContainer.querySelector('.data-optative').textContent === 'true';

    // Extract lists
    const professors = Array.from(dataContainer.querySelectorAll('.data-professors li')).map(li => ({
        id: li.getAttribute('data-id'),
        name: li.textContent
    }));
    const prerequisites = Array.from(dataContainer.querySelectorAll('.data-prerequisites li')).map(li => ({
        id: li.getAttribute('data-id'),
        text: li.textContent
    }));

    // Populate Modal Content
    document.getElementById('modal-subject-code').textContent = code;
    document.getElementById('modal-subject-name').textContent = name;
    document.getElementById('modal-subject-workload').textContent = workload + 'h';
    document.getElementById('modal-subject-credits').textContent = credits;

    const natureEl = document.getElementById('modal-subject-nature');
    natureEl.textContent = optative ? 'Optativa' : 'Obrigatória';


    // Populate list items (Prerequisites)
    const prereqList = document.getElementById('modal-subject-prerequisites');
    prereqList.innerHTML = '';
    if (prerequisites.length === 0) {
        prereqList.innerHTML = `
            <div class="empty-state-card-inline" style="padding: 0.5rem 0.75rem; border: 1px dashed var(--border); border-radius: var(--radius-md); background: var(--surface-elevated); display: inline-flex; align-items: center; gap: 0.5rem; margin-top: 0.25rem;">
                <span style="font-size: 0.875rem; color: var(--text-secondary); font-weight: 500;">Sem pré-requisitos</span>
            </div>
        `;
    } else {
        const subjectId = currentSubjectId;
        prerequisites.forEach(prereq => {
            const li = document.createElement('li');
            li.className = 'info-list-item clickable';
            li.style.display = 'inline-flex';
            li.style.alignItems = 'center';
            li.style.gap = '0.5rem';

            const span = document.createElement('span');
            span.textContent = prereq.text;
            li.appendChild(span);

            li.addEventListener('click', (e) => {
                if (e.target.closest('form') || e.target.closest('button')) {
                    return;
                }
                closeModal();
                const targetCard = document.getElementById('subject-' + prereq.id) || document.querySelector(`.subject-card[data-id="${prereq.id}"]`);
                if (targetCard) {
                    const accordion = targetCard.closest('.semester-accordion');
                    if (accordion && !accordion.classList.contains('open')) {
                        const header = accordion.querySelector('.accordion-header');
                        toggleSemester(header);
                    }
                    setTimeout(() => {
                        targetCard.scrollIntoView({behavior: 'smooth', block: 'center'});
                        targetCard.style.boxShadow = '0 0 0 4px var(--primary)';
                        targetCard.style.transform = 'scale(1.03)';
                        setTimeout(() => {
                            targetCard.style.boxShadow = '';
                            targetCard.style.transform = '';
                            openSubjectModal(targetCard);
                        }, 800);
                    }, 350);
                }
            });

            if (isEditModeActive()) {
                const form = document.createElement('form');
                form.action = '/matriz/prerequisito/desassociar';
                form.method = 'post';
                form.style.display = 'inline-flex';
                form.style.alignItems = 'center';

                const csrfInput = document.querySelector('input[name="_csrf"]');
                if (csrfInput) {
                    const inputCsrf = document.createElement('input');
                    inputCsrf.type = 'hidden';
                    inputCsrf.name = '_csrf';
                    inputCsrf.value = csrfInput.value;
                    form.appendChild(inputCsrf);
                }

                const inputSubject = document.createElement('input');
                inputSubject.type = 'hidden';
                inputSubject.name = 'subjectId';
                inputSubject.value = subjectId;
                form.appendChild(inputSubject);

                const inputPrereq = document.createElement('input');
                inputPrereq.type = 'hidden';
                inputPrereq.name = 'prerequisiteId';
                inputPrereq.value = prereq.id;
                form.appendChild(inputPrereq);

                const button = document.createElement('button');
                button.type = 'submit';
                button.className = 'btn-unassign';
                button.title = 'Desassociar pré-requisito';
                button.setAttribute('aria-label', 'Desassociar pré-requisito');
                button.innerHTML = '&times;';
                form.appendChild(button);

                li.appendChild(form);
            }
            prereqList.appendChild(li);
        });
    }

    // Populate list items (Professors)
    const profList = document.getElementById('modal-subject-professors');
    profList.innerHTML = '';
    if (professors.length === 0) {
        profList.innerHTML = `
            <div class="empty-state-card-inline" style="padding: 0.75rem; border: 1px dashed var(--border); border-radius: var(--border-radius); background: var(--background); display: flex; align-items: center; gap: 0.5rem; margin-top: 0.5rem; width: 100%;">
                <svg xmlns="http://www.w3.org/2000/svg" fill="none" viewBox="0 0 24 24" stroke="currentColor" width="20" height="20" style="color: var(--text-secondary); flex-shrink: 0;">
                    <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M13 16h-1v-4h-1m1-4h.01M21 12a9 9 0 11-18 0 9 9 0 0118 0z" />
                </svg>
                <span style="font-size: 0.85rem; color: var(--text-secondary); line-height: 1.4; text-align: left;">Informações em fase de mapeamento. Os dados estão sendo revisados e integrados ao sistema.</span>
            </div>
        `;
    } else {
        professors.forEach(prof => {
            const li = document.createElement('li');
            li.className = 'info-list-item clickable';

            const span = document.createElement('span');
            span.textContent = prof.name;
            li.appendChild(span);

            li.addEventListener('click', () => {
                if (prof.id) {
                    window.location.href = '/docentes#professor-' + prof.id;
                } else {
                    window.location.href = '/docentes';
                }
            });
            profList.appendChild(li);
        });
    }

    if (IS_STUDENT) {
        const editBtn = document.getElementById('btn-edit-subject');
        if (editBtn) editBtn.style.display = 'none';

        const studentActions = document.getElementById('student-actions');
        if (studentActions) studentActions.style.display = 'block';

        const errorMsgEl = document.getElementById('student-error-message');
        if (errorMsgEl) {
            errorMsgEl.textContent = '';
            errorMsgEl.style.display = 'none';
        }

        renderStudentButtons(currentSubjectId);
    } else {
        const studentActions = document.getElementById('student-actions');
        if (studentActions) studentActions.style.display = 'none';
    }

    // Show modal with animation
    if (modal) {
        modal.classList.add('active');
    }

    // Trap focus or add accessibility listener
    document.addEventListener('keydown', handleEscapeKey);
}

function closeModal() {
    if (modal) {
        modal.classList.remove('active');
    }
    document.removeEventListener('keydown', handleEscapeKey);
}

function handleEscapeKey(event) {
    if (event.key === 'Escape') {
        closeModal();
    }
}

// === DOM Content Loaded Handlers ===
document.addEventListener('DOMContentLoaded', () => {
    // Connect modal action buttons
    const editBtn = document.getElementById('btn-edit-subject');
    if (editBtn) {
        editBtn.addEventListener('click', () => toggleEditMode(true));
    }

    const cancelEditBtn = document.getElementById('btn-cancel-edit-subject');
    if (cancelEditBtn) {
        cancelEditBtn.addEventListener('click', () => toggleEditMode(false));
    }

    const modalCloseBtns = document.querySelectorAll('.modal-close');
    modalCloseBtns.forEach(btn => {
        btn.addEventListener('click', closeModal);
    });

    const modalCloseFooterBtn = document.querySelector('#modal-view-mode .modal-footer .btn-primary');
    if (modalCloseFooterBtn) {
        modalCloseFooterBtn.addEventListener('click', closeModal);
    }

    if (modal) {
        modal.addEventListener('click', (event) => {
            if (event.target === modal) {
                closeModal();
            }
        });
    }

    // Connect toast close buttons
    document.querySelectorAll('.toast-close').forEach(button => {
        button.addEventListener('click', function() {
            this.parentElement.remove();
        });
    });

    // 1. Toast Auto-Dismiss
    const toasts = document.querySelectorAll('.toast');
    toasts.forEach(function(toast, index) {
        toast.style.animationDelay = (index * 0.15) + 's';
        setTimeout(function() {
            toast.classList.add('toast-fade-out');
            setTimeout(function() { toast.remove(); }, 400);
        }, 6000 + (index * 150));
    });

    // 2. Mobile Menu Toggle
    const menuToggle = document.getElementById('mobile-menu-toggle');
    const navMenu = document.getElementById('header-nav-menu');
    
    if (menuToggle && navMenu) {
        menuToggle.addEventListener('click', () => {
            const isActive = navMenu.classList.toggle('active');
            menuToggle.setAttribute('aria-expanded', isActive);
        });

        document.addEventListener('click', (event) => {
            if (!menuToggle.contains(event.target) && !navMenu.contains(event.target)) {
                navMenu.classList.remove('active');
                menuToggle.setAttribute('aria-expanded', 'false');
            }
        });
    }

    // 3. Combined real-time search and nature filtering for subjects
    const searchInput = document.getElementById('search-subject-input');
    const clearBtn = document.getElementById('clear-search-btn');
    const accordions = document.querySelectorAll('.semester-accordion');
    const globalEmptyMsg = document.getElementById('no-subjects-found-msg');

    window.activeNatureFilter = 'all';

    const btnFilterAll = document.getElementById('btn-filter-all');
    const btnFilterMandatory = document.getElementById('btn-filter-mandatory');
    const btnFilterOptative = document.getElementById('btn-filter-optative');

    if (btnFilterAll) btnFilterAll.addEventListener('click', () => filterNature('all'));
    if (btnFilterMandatory) btnFilterMandatory.addEventListener('click', () => filterNature('mandatory'));
    if (btnFilterOptative) btnFilterOptative.addEventListener('click', () => filterNature('optative'));

    window.filterNature = filterNature;

    function filterNature(nature) {
        window.activeNatureFilter = nature;
        
        if (btnFilterAll) btnFilterAll.classList.toggle('active', nature === 'all');
        if (btnFilterMandatory) btnFilterMandatory.classList.toggle('active', nature === 'mandatory');
        if (btnFilterOptative) btnFilterOptative.classList.toggle('active', nature === 'optative');
        
        applyCombinedFilter();
    }

    // Bind event listeners to accordion headers
    accordions.forEach(accordion => {
        const header = accordion.querySelector('.accordion-header');
        if (header) {
            header.addEventListener('click', () => toggleSemester(header));
            header.addEventListener('keydown', (event) => {
                if (event.key === 'Enter' || event.key === ' ') {
                    event.preventDefault();
                    toggleSemester(header);
                }
            });
        }
    });

    // Bind event listeners to subject cards
    const subjectCards = document.querySelectorAll('.subject-card');
    subjectCards.forEach(card => {
        card.addEventListener('click', () => openSubjectModal(card));
        card.addEventListener('keydown', (event) => {
            if (event.key === 'Enter' || event.key === ' ') {
                event.preventDefault();
                openSubjectModal(card);
            }
        });
    });

    function applyCombinedFilter() {
        const query = searchInput ? searchInput.value.toLowerCase().trim() : '';

        if (clearBtn) {
            clearBtn.style.display = query === '' ? 'none' : 'block';
        }

        let totalVisible = 0;

        accordions.forEach(accordion => {
            const cards = accordion.querySelectorAll('.subject-card');
            let visibleInSemester = 0;

            cards.forEach(card => {
                const titleEl = card.querySelector('.subject-card-title');
                const codeEl = card.querySelector('.subject-code-badge');
                const title = titleEl ? titleEl.textContent.toLowerCase() : '';
                const code = codeEl ? codeEl.textContent.toLowerCase() : '';
                
                const matchesSearch = query === '' || title.includes(query) || code.includes(query);
                
                const isOptative = card.getAttribute('data-optative') === 'true';
                let matchesNature = false;
                if (window.activeNatureFilter === 'all') {
                    matchesNature = true;
                } else if (window.activeNatureFilter === 'mandatory') {
                    matchesNature = !isOptative;
                } else if (window.activeNatureFilter === 'optative') {
                    matchesNature = isOptative;
                }

                if (matchesSearch && matchesNature) {
                    card.style.display = '';
                    visibleInSemester++;
                } else {
                    card.style.display = 'none';
                }
            });

            if (visibleInSemester > 0) {
                accordion.style.display = '';
                totalVisible++;

                // Auto-open sections when actively searching or filtering nature
                if (query !== '' || window.activeNatureFilter !== 'all') {
                    accordion.classList.add('open');
                }

                const originalEmpty = accordion.querySelector('.empty-semester');
                if (originalEmpty) originalEmpty.style.display = 'none';
            } else {
                accordion.style.display = 'none';
            }
        });

        if (globalEmptyMsg) {
            if (totalVisible === 0) {
                globalEmptyMsg.style.display = 'block';
            } else {
                globalEmptyMsg.style.display = 'none';
            }
        }
    }

    if (searchInput && clearBtn) {
        searchInput.addEventListener('input', applyCombinedFilter);
        clearBtn.addEventListener('click', () => {
            searchInput.value = '';
            applyCombinedFilter();
            searchInput.focus();
        });
    }

    // 4. Modo de Edição Logic
    const btnToggleEditMode = document.getElementById('btn-toggle-edit-mode');
    const gradeGrid = document.querySelector('.grade-grid');

    function updateEditModeUI() {
        const active = isEditModeActive();
        const btnToggleAdminDrawer = document.getElementById('btn-toggle-admin-drawer');
        if (active && btnToggleEditMode) {
            if (gradeGrid) gradeGrid.classList.remove('edit-mode-hidden');
            btnToggleEditMode.textContent = 'Desativar Modo de Edição';
            btnToggleEditMode.style.backgroundColor = 'var(--primary)';
            btnToggleEditMode.style.color = '#ffffff';
            btnToggleEditMode.style.borderColor = 'var(--primary)';
            if (btnToggleAdminDrawer) btnToggleAdminDrawer.style.display = 'inline-flex';
        } else {
            if (gradeGrid) gradeGrid.classList.add('edit-mode-hidden');
            if (btnToggleEditMode) {
                btnToggleEditMode.textContent = 'Ativar Modo de Edição';
                btnToggleEditMode.style.backgroundColor = 'var(--surface)';
                btnToggleEditMode.style.color = 'var(--text-primary)';
                btnToggleEditMode.style.borderColor = 'var(--border)';
            }
            if (btnToggleAdminDrawer) btnToggleAdminDrawer.style.display = 'none';
        }
    }

    if (gradeGrid) {
        // Initialize state
        updateEditModeUI();

        if (btnToggleEditMode) {
            btnToggleEditMode.addEventListener('click', () => {
                const active = isEditModeActive();
                localStorage.setItem('matrizEditModeActive', !active ? 'true' : 'false');
                updateEditModeUI();
            });
        }
    }

    if (IS_STUDENT) {
        fetchAndRenderStudentProgress();
    }

    // Hash routing to focus and open a specific subject card
    const hash = window.location.hash;
    if (hash && hash.startsWith('#subject-')) {
        const subjectId = hash.replace('#subject-', '');
        const targetCard = document.getElementById('subject-' + subjectId) || document.querySelector(`.subject-card[data-id="${subjectId}"]`);
        if (targetCard) {
            setTimeout(() => {
                const accordion = targetCard.closest('.semester-accordion');
                if (accordion && !accordion.classList.contains('open')) {
                    const header = accordion.querySelector('.accordion-header');
                    toggleSemester(header);
                }
                setTimeout(() => {
                    targetCard.scrollIntoView({ behavior: 'smooth', block: 'center' });
                    targetCard.style.boxShadow = '0 0 0 4px var(--primary-color)';
                    targetCard.style.transform = 'scale(1.03)';
                    
                    setTimeout(() => {
                        targetCard.style.boxShadow = '';
                        targetCard.style.transform = '';
                        openSubjectModal(targetCard);
                    }, 800);
                }, 350);
            }, 500);
        }
    }

    // Admin mobile drawer logic
    const btnToggleAdminDrawer = document.getElementById('btn-toggle-admin-drawer');
    const btnCloseAdminDrawer = document.getElementById('btn-close-admin-drawer');
    const adminFormAside = document.getElementById('admin-form-aside');

    function toggleAdminDrawer(open) {
        if (adminFormAside) {
            if (open) {
                adminFormAside.classList.add('active');
            } else {
                adminFormAside.classList.remove('active');
            }
        }
    }

    if (btnToggleAdminDrawer) {
        btnToggleAdminDrawer.addEventListener('click', () => toggleAdminDrawer(true));
    }
    if (btnCloseAdminDrawer) {
        btnCloseAdminDrawer.addEventListener('click', () => toggleAdminDrawer(false));
    }
});
