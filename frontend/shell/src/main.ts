import { createPluginHost } from "@glimpse/frontend-core";
import "./style.css";

const root = document.getElementById("glimpse-plugins");
if (!root) {
  throw new Error("Missing #glimpse-plugins mount point");
}

createPluginHost({ root }).then((loaded) => {
  if (loaded.length === 0) {
    root.innerHTML =
      '<p class="glimpse-empty">No plugins installed. Add a plugin JAR to the classpath and reload.</p>';
  }
}).catch((error) => {
  root.innerHTML = `<pre class="glimpse-error">${String(error)}</pre>`;
});
