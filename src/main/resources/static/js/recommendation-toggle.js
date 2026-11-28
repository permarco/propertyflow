(() => {
    // Die Seite ersetzt den Empfehlungsbereich bei jeder Aktualisierung; der gewählte Zustand bleibt erhalten.
    const storageKey = 'propertyflow-recommendation-open';
    let open = true;
    try {
        if (localStorage.getItem(storageKey) === 'false') open = false;
    } catch {
        // Ohne Browserspeicher gilt die Auswahl für die aktuelle Seite.
    }

    function apply() {
        const details = document.querySelector('[data-recommendation]');
        if (details && details.open !== open) details.open = open;
    }

    document.addEventListener('toggle', event => {
        if (!event.target.matches?.('[data-recommendation]')) return;
        open = event.target.open;
        try {
            localStorage.setItem(storageKey, String(open));
        } catch {
            // Die Bedienung bleibt auch bei gesperrtem Browserspeicher möglich.
        }
    }, true);
    document.addEventListener('propertyflow-case-refreshed', apply);
    apply();
})();
