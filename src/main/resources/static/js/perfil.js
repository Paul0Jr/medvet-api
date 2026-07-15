document.addEventListener('DOMContentLoaded', function () {
    // === Segmented Control Chip Clicks ===
    function selectChip(button) {
        const control = button.parentElement;
        const subjectId = control.getAttribute('data-subject-id');
        const status = button.getAttribute('data-status');

        // Update hidden select
        const select = document.querySelector(`select[name="status-${subjectId}"]`);
        if (select) {
            select.value = status;
        }

        // Toggle active states on chips
        control.querySelectorAll('.status-chip').forEach(chip => {
            chip.classList.remove('active');
        });
        button.classList.add('active');
    }

    // === Semester-Level Quick Actions ===
    function approveSemester(button) {
        const semId = button.getAttribute('data-semester');
        const container = document.querySelector(`.subject-edit-list[data-semester-id="${semId}"]`);
        if (container) {
            container.querySelectorAll('.status-segmented-control').forEach(control => {
                const btnConcluida = control.querySelector('.chip-concluida');
                if (btnConcluida) {
                    selectChip(btnConcluida);
                }
            });
        }
    }

    function clearSemester(button) {
        const semId = button.getAttribute('data-semester');
        const container = document.querySelector(`.subject-edit-list[data-semester-id="${semId}"]`);
        if (container) {
            container.querySelectorAll('.status-segmented-control').forEach(control => {
                const btnNone = control.querySelector('.chip-none');
                if (btnNone) {
                    selectChip(btnNone);
                }
            });
        }
    }

    // === Edit Name Toggle ===
    function toggleEditForm() {
        const form = document.getElementById('edit-name-form');
        const btn = document.getElementById('btn-toggle-edit');
        if (form.classList.contains('hidden')) {
            form.classList.remove('hidden');
            btn.classList.add('hidden');
        } else {
            form.classList.add('hidden');
            btn.classList.remove('hidden');
        }
    }

    // === Tab Switching ===
    function switchTab(tabId, btnElement) {
        const panes = document.querySelectorAll('.tab-pane');
        panes.forEach(pane => pane.classList.remove('active'));

        const buttons = document.querySelectorAll('.tab-btn');
        buttons.forEach(btn => btn.classList.remove('active'));

        const targetPane = document.getElementById(tabId);
        if (targetPane) {
            targetPane.classList.add('active');
        }
        btnElement.classList.add('active');
    }

    // === Semester Accordion Toggle ===
    function toggleSemester(header) {
        const accordion = header.parentElement;
        const content = accordion.querySelector('.semester-content');
        const isOpen = accordion.classList.contains('open');

        if (isOpen) {
            content.style.maxHeight = content.scrollHeight + 'px';
            content.offsetHeight; // force repaint
            content.style.maxHeight = '0px';
            content.style.opacity = '0';
            content.style.overflow = 'hidden';
            accordion.classList.remove('open');
        } else {
            content.style.maxHeight = content.scrollHeight + 'px';
            content.style.opacity = '1';
            accordion.classList.add('open');
            setTimeout(() => {
                if (accordion.classList.contains('open')) {
                    content.style.maxHeight = 'none';
                    content.style.overflow = 'visible';
                }
            }, 350);
        }
    }

    // Attach click listeners to status chips
    document.querySelectorAll('.status-chip').forEach(chip => {
        chip.addEventListener('click', function() {
            selectChip(this);
        });
    });

    // Attach click listeners to semester approve buttons
    document.querySelectorAll('.btn-sem-approve').forEach(btn => {
        btn.addEventListener('click', function() {
            approveSemester(this);
        });
    });

    // Attach click listeners to semester clear buttons
    document.querySelectorAll('.btn-sem-clear').forEach(btn => {
        btn.addEventListener('click', function() {
            clearSemester(this);
        });
    });

    // Attach click listener to edit name toggle button
    const btnToggleEdit = document.getElementById('btn-toggle-edit');
    if (btnToggleEdit) {
        btnToggleEdit.addEventListener('click', toggleEditForm);
    }

    // Attach click listener to cancel edit name button
    const btnCancelEdit = document.getElementById('btn-cancel-edit');
    if (btnCancelEdit) {
        btnCancelEdit.addEventListener('click', toggleEditForm);
    }

    // Attach click listeners to tab buttons
    document.querySelectorAll('.tab-btn').forEach(btn => {
        btn.addEventListener('click', function() {
            const tabId = this.getAttribute('data-tab');
            switchTab(tabId, this);
        });
    });

    // Attach click and keydown listeners to semester headers
    document.querySelectorAll('.semester-header').forEach(header => {
        header.addEventListener('click', function() {
            toggleSemester(this);
        });
        header.addEventListener('keydown', function(event) {
            if (event.key === 'Enter' || event.key === ' ') {
                event.preventDefault();
                toggleSemester(this);
            }
        });
    });

    // Prevent accordion toggle when clicking on semester actions
    document.querySelectorAll('.semester-actions-wrapper').forEach(wrapper => {
        wrapper.addEventListener('click', function(event) {
            event.stopPropagation();
        });
    });

    // Attach close listeners to toasts
    document.querySelectorAll('.toast-close').forEach(button => {
        button.addEventListener('click', function() {
            this.parentElement.remove();
        });
    });

    // Bulk action to approve all currently CURSANDO subjects
    const btnApproveAllEnrolled = document.getElementById('btn-approve-all-enrolled');
    if (btnApproveAllEnrolled) {
        btnApproveAllEnrolled.addEventListener('click', function() {
            const hiddenSelects = document.querySelectorAll('.status-select-hidden');
            let count = 0;
            hiddenSelects.forEach(select => {
                if (select.value === 'CURSANDO') {
                    const subjectId = select.name.replace('status-', '');
                    const control = document.querySelector(`.status-segmented-control[data-subject-id="${subjectId}"]`);
                    if (control) {
                        const btnConcluida = control.querySelector('.chip-concluida');
                        if (btnConcluida) {
                            selectChip(btnConcluida);
                            count++;
                        }
                    }
                }
            });

            if (count > 0) {
                alert(`${count} disciplina(s) em andamento foram alteradas para 'Concluída'! Não se esqueça de clicar em 'Salvar Alterações' no final da página.`);
            } else {
                alert("Nenhuma disciplina está marcada como 'Cursando' no momento.");
            }
        });
    }

    // Controle do Menu Hambúrguer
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

    // Toast auto-dismiss control
    const toasts = document.querySelectorAll('.toast');
    toasts.forEach(function (toast, index) {
        // Stagger the appearance
        toast.style.animationDelay = (index * 0.15) + 's';
        // Auto-remove after 6 seconds (+ stagger delay)
        setTimeout(function () {
            toast.classList.add('toast-fade-out');
            setTimeout(function () {
                toast.remove();
            }, 400);
        }, 6000 + (index * 150));
    });
});
