const loginForm = document.querySelector("#login-form");
const loginMessage = document.querySelector("#login-message");
const loginSubmit = document.querySelector("#login-submit");

loginForm.addEventListener("submit", async (event) => {
  event.preventDefault();
  loginMessage.textContent = "";
  loginSubmit.disabled = true;

  const values = new FormData(loginForm);
  try {
    const response = await fetch("./api/auth/login", {
      method: "POST",
      headers: {
        Accept: "application/json",
        "Content-Type": "application/json",
      },
      body: JSON.stringify({
        username: values.get("username").trim(),
        password: values.get("password"),
      }),
    });
    const result = await response.json().catch(() => ({}));
    if (!response.ok) {
      loginMessage.textContent = result.message || "Sign in failed.";
      return;
    }
    window.location.assign("./");
  } catch (error) {
    loginMessage.textContent =
      "Unable to sign in. Check your connection and try again.";
  } finally {
    loginSubmit.disabled = false;
  }
});
