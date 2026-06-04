import {
  acceptPluginUpdate,
  definePlugin,
  type PluginContext,
} from "@glimpse/frontend-core";

interface Greeting {
  message: string;
  timestamp: string;
}

/**
 * The example plugin's UI. It is mounted by the host into its own container and
 * talks to the backend endpoints contributed by the SAME plugin JAR.
 */
export default definePlugin({
  id: "example",

  mount(element: HTMLElement, context: PluginContext) {
    context.log("example plugin mounting");

    element.innerHTML = `
      <h2>Example Plugin</h2>
      <p>This widget and the API it calls ship in one JAR.</p>
      <button type="button" class="example-ping">Ping backend</button>
      <pre class="example-output" aria-live="polite"></pre>
    `;

    const button = element.querySelector<HTMLButtonElement>(".example-ping")!;
    const output = element.querySelector<HTMLPreElement>(".example-output")!;

    const onClick = async () => {
      button.disabled = true;
      try {
        const response = await fetch(`${context.baseUrl}/api/example/ping`);
        const greeting = (await response.json()) as Greeting;
        output.textContent = `${greeting.message}\n(${greeting.timestamp})`;
      } catch (error) {
        output.textContent = `Request failed: ${String(error)}`;
      } finally {
        button.disabled = false;
      }
    };

    button.addEventListener("click", onClick);

    // Teardown handed back to the host for when the plugin is unmounted.
    return () => button.removeEventListener("click", onClick);
  },
});

// Dev-only: make this plugin a self-accepting HMR boundary so edits remount it
// in place (disposing the old instance and re-running mount) without a full
// page reload. The literal `import.meta.hot.accept` is what tells Vite this
// module is its own boundary; the actual remount is handled by the host.
if (import.meta.hot) {
  import.meta.hot.accept((module) => acceptPluginUpdate(module?.default));
}
