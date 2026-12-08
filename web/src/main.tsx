import { render } from "preact";
import { App } from "./app";
import { strings } from "./strings";
import "./styles/fonts.css";
import "./styles/tokens.css";
import "./styles/app.css";

const root = document.getElementById("app");

if (!root) {
  throw new Error(strings.missingRoot);
}

render(<App />, root);
