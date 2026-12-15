// InMethod Grid 11.0.0 still calls jQuery for these keys even with its YUI backend.
InMethod.editKeyUp = function (element, event) {
    if (event.key !== "Enter" && event.key !== "Escape") {
        return true;
    }
    const action = event.key === "Enter" ? "a.imxt-edit-submit" : "a.imxt-edit-cancel";
    element.closest("tr.imxt-grid-row")?.querySelector(action)?.click();
    return false;
};
