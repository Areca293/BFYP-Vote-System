(function () {
    const display = document.getElementById("code");
    const characters = "1234567890abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ";

    function refresh() {
        let code = "";
        for (let index = 0; index < 4; index++) {
            code += characters[Math.floor(Math.random() * characters.length)];
        }
        display.value = code;
    }

    display.addEventListener("click", refresh);
    refresh();
})();
