import { appVersion } from "@ruviia/core";
import { strings } from "./strings";

export function App() {
  return (
    <main class="home">
      <h1>{strings.appName}</h1>
      <p>{strings.versionLabel(appVersion())}</p>
    </main>
  );
}
