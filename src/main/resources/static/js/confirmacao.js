document.addEventListener('DOMContentLoaded', function() {
    const form = document.getElementById('reenviar-form');
    const button = document.getElementById('btn-reenviar');
    const timerSpan = document.getElementById('token-timer');
    const timerContainer = document.getElementById('token-timer-container');

    // 60-second cooldown logic using LocalStorage
    const cooldownKey = 'confirmacao_reenviar_cooldown_expiry';

    function startCooldown(expiryTime) {
        button.disabled = true;
        
        function updateButton() {
            const now = Date.now();
            const timeLeft = expiryTime - now;
            if (timeLeft <= 0) {
                button.disabled = false;
                button.textContent = 'Solicitar Novo Link de Confirmação';
                localStorage.removeItem(cooldownKey);
            } else {
                const seconds = Math.ceil(timeLeft / 1000);
                button.textContent = `Reenviar em ${seconds}s`;
                setTimeout(updateButton, 1000);
            }
        }
        updateButton();
    }

    const existingExpiry = localStorage.getItem(cooldownKey);
    if (existingExpiry) {
        const expiryTime = parseInt(existingExpiry, 10);
        if (expiryTime > Date.now()) {
            startCooldown(expiryTime);
        } else {
            localStorage.removeItem(cooldownKey);
        }
    }

    if (form) {
        form.addEventListener('submit', function() {
            const newExpiry = Date.now() + 60000;
            localStorage.setItem(cooldownKey, newExpiry);
            // Disable button immediately to prevent double submissions
            button.disabled = true;
            button.textContent = 'Reenviar em 60s';
        });
    }

    // 15-minute countdown logic
    if (timerSpan && timerContainer) {
        const totalSeconds = 15 * 60; // 900 seconds
        const pageLoadTime = Date.now();
        
        function updateExpiryTimer() {
            const elapsed = Math.floor((Date.now() - pageLoadTime) / 1000);
            const remaining = totalSeconds - elapsed;
            
            if (remaining <= 0) {
                timerContainer.textContent = 'O link expirou, por favor, clique em reenviar.';
                timerContainer.style.color = '#ef4444'; // red warning color
            } else {
                const minutes = Math.floor(remaining / 60);
                const seconds = remaining % 60;
                const formattedMinutes = minutes.toString().padStart(2, '0');
                const formattedSeconds = seconds.toString().padStart(2, '0');
                timerSpan.textContent = `${formattedMinutes}:${formattedSeconds}`;
                setTimeout(updateExpiryTimer, 1000);
            }
        }
        updateExpiryTimer();
    }
});
