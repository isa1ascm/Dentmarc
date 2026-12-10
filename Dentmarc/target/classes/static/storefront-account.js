(function () {
    const api = window.DentmarcAPI;
    const accountForm = document.getElementById("account-form");
    const accountMessage = document.getElementById("account-message");
    const ordersMessage = document.getElementById("orders-message");
    const orderList = document.getElementById("order-list");

    function renderAccount(user) {
        document.getElementById("account-welcome").textContent = "Hola, " + user.nombre;
        document.getElementById("account-first-name").value = user.nombre;
        document.getElementById("account-last-name").value = user.apellidos;
        document.getElementById("account-email").value = user.email;
        document.getElementById("account-phone").value = user.telefono;
        document.getElementById("account-practice").value = user.tipoPractica;
    }

    function addText(parent, tagName, className, text) {
        const element = document.createElement(tagName);
        if (className) {
            element.className = className;
        }
        element.textContent = text;
        parent.appendChild(element);
        return element;
    }

    function renderOrders(orders) {
        orderList.replaceChildren();
        if (orders.length === 0) {
            ordersMessage.textContent = "Aún no tienes pedidos. Explora el catálogo para comenzar tu compra.";
            return;
        }
        ordersMessage.textContent = "";
        orders.forEach(function (order) {
            const card = document.createElement("article");
            card.className = "order-card";
            const header = document.createElement("div");
            header.className = "order-card-header";
            addText(header, "h3", "", "Pedido #" + order.id);
            addText(header, "span", "estado camino", order.estado.replace(/_/g, " "));
            card.appendChild(header);

            const date = new Date(order.fecha);
            addText(card, "p", "texto-suave", "Fecha: " + new Intl.DateTimeFormat("es-MX", {
                dateStyle: "medium",
                timeStyle: "short"
            }).format(date));
            addText(card, "p", "texto-suave", "Entrega: " + order.direccionEntrega);
            const items = document.createElement("ul");
            order.items.forEach(function (item) {
                addText(items, "li", "", item.nombreProducto + " · " + item.cantidad + " × "
                    + api.formatPrice(item.precioUnitario));
            });
            card.appendChild(items);
            addText(card, "p", "order-total", "Total: " + api.formatPrice(order.total));
            orderList.appendChild(card);
        });
    }

    async function loadAccount() {
        const user = await api.request("/account", { auth: true });
        renderAccount(user);
    }

    async function loadOrders() {
        const orders = await api.request("/orders", { auth: true });
        renderOrders(orders);
    }

    document.addEventListener("DOMContentLoaded", async function () {
        if (!api.requireAuthentication()) {
            return;
        }
        try {
            await loadAccount();
        } catch (error) {
            if (error.status === 401) {
                api.handleUnauthorized();
            } else {
                api.showMessage(accountMessage, error.message, true);
            }
        }
        try {
            await loadOrders();
        } catch (error) {
            if (error.status === 401) {
                api.handleUnauthorized();
            } else {
                ordersMessage.textContent = error.message;
                ordersMessage.classList.add("api-error");
            }
        }

        accountForm.addEventListener("submit", async function (event) {
            event.preventDefault();
            api.showMessage(accountMessage, "", false);
            const submitButton = accountForm.querySelector("button[type=submit]");
            submitButton.disabled = true;
            try {
                const user = await api.request("/account", {
                    method: "PUT",
                    auth: true,
                    body: {
                        nombre: accountForm.elements.nombre.value,
                        apellidos: accountForm.elements.apellidos.value,
                        telefono: accountForm.elements.telefono.value,
                        tipoPractica: accountForm.elements.tipoPractica.value
                    }
                });
                renderAccount(user);
                api.showMessage(accountMessage, "Tus datos se actualizaron correctamente.", false);
            } catch (error) {
                if (error.status === 401) {
                    api.handleUnauthorized();
                } else {
                    api.showMessage(accountMessage, error.message, true);
                }
            } finally {
                submitButton.disabled = false;
            }
        });

        document.getElementById("logout-button").addEventListener("click", function () {
            sessionStorage.removeItem(api.tokenKey);
            window.location.assign("/inicio");
        });
    });
})();
