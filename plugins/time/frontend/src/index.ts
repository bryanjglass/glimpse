import {
  acceptPluginUpdate,
  definePlugin,
  type PluginContext,
} from "@glimpse/frontend-core";

interface ServerTime {
  iso: string;
  zone: string;
  epochMillis: number;
}

/**
 * A live clock. On mount it syncs once with the server, records the offset
 * between server and browser clocks, then ticks locally every second — and
 * returns a teardown that clears the interval, exercising the host's unmount
 * contract.
 */
export default definePlugin({
  id: "time",

  mount(element: HTMLElement, context: PluginContext) {
    context.log("time plugin mounting");

    element.innerHTML = `
      <h2>Server Clock</h2>
      <p>Synced once with the backend, then ticking locally.</p>
      <p class="time-zone"></p>
      <output class="time-display" style="font-size:2rem;font-variant-numeric:tabular-nums">--:--:--</output>
    `;

    const zoneEl = element.querySelector<HTMLParagraphElement>(".time-zone")!;
    const display = element.querySelector<HTMLOutputElement>(".time-display")!;

    let offsetMillis = 0;
    let timer: ReturnType<typeof setInterval> | undefined;

    const render = () => {
      const serverNow = new Date(Date.now() + offsetMillis);
      display.textContent = serverNow.toLocaleTimeString();
    };

    fetch(`${context.baseUrl}/api/time/now`)
      .then((response) => response.json() as Promise<ServerTime>)
      .then((time) => {
        offsetMillis = time.epochMillis - Date.now();
        zoneEl.textContent = `Server timezone: ${time.zone}`;
        render();
        timer = setInterval(render, 1000);
      })
      .catch((error) => {
        display.textContent = `Failed to sync: ${String(error)}`;
      });

    return () => {
      if (timer !== undefined) {
        clearInterval(timer);
      }
    };
  },
});

// Dev-only: self-accepting HMR boundary so edits remount this plugin in place
// (clearing the old interval via its teardown) without a full page reload.
if (import.meta.hot) {
  import.meta.hot.accept((module) => acceptPluginUpdate(module?.default));
}
