document.addEventListener("click", function (event) {
    const passwordButton = event.target.closest("[data-toggle-password]");
    if (passwordButton) {
        const input = passwordButton.closest(".input-group").querySelector("input");
        const mostrar = input.type === "password";
        input.type = mostrar ? "text" : "password";
        passwordButton.setAttribute("aria-label", mostrar ? "Ocultar contraseña" : "Mostrar contraseña");
    }

    const editButton = event.target.closest("[data-edit-row]");
    if (editButton) {
        const row = editButton.closest("tr");
        row.querySelectorAll("[data-edit-field]").forEach(function (field) {
            field.disabled = false;
            field.readOnly = false;
        });
        row.querySelector("[data-save-row]").hidden = false;
        editButton.hidden = true;
    }
});
