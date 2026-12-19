# Language changing in Krishi-AI

## Method used

The frontend uses the **Google Translate website widget** to change the displayed language. It translates page content through Google's service; the project does not maintain a separate set of translated text files for this widget.

The original page language is English (`en`). Users can choose a language from the dropdown in the navigation bar. On desktop it appears in the navigation bar; on smaller screens it appears in the mobile navigation menu.

## How it works

1. The React component `frontend/src/components/GoogleTranslate.jsx` loads Google's translation script from `https://translate.google.com/translate_a/element.js`.
2. The script calls `window.googleTranslateInit`, which creates a `google.translate.TranslateElement` inside the `google_element` HTML element.
3. The widget is configured with English as the page language and the language codes listed below in `includedLanguages`.
4. When a user selects a language, the Google widget handles the page translation.

`frontend/src/components/Navbar.jsx` places the component in the navigation bar. `frontend/src/styles/Translate.css` and styles inside the component control the widget's appearance. The translation script must be reachable for the widget to work, and automatic translation may not accurately translate every item or dynamically displayed content.

## Functions, hooks and methods used

| Name | Purpose |
| --- | --- |
| `GoogleTranslate` | React component that sets up and displays the language selector. |
| `useEffect` | Runs the widget setup when the component mounts and cleans up the scroll listener and observer when it unmounts. |
| `useState` | Stores the `isVisible` state, updated according to the page's scroll position. The current JSX assigns an empty class in either state, so this state does not currently hide the selector. |
| `window.googleTranslateInit` | Callback used to initialize the widget. If Google's translation API is not ready, it retries using `setTimeout`. |
| `google.translate.TranslateElement` | Google's constructor for creating the translation widget, configured with the source language, allowed languages and layout. |
| `loadGoogleTranslateScript` | Checks for the script by ID, then creates and appends it to the document if it is absent. |
| `document.getElementById`, `document.createElement`, `appendChild` | Browser DOM methods used to find or add the Google script. |
| `cleanUI` | Adjusts the widget's appearance by clearing text nodes and hiding an image inside the Google gadget. |
| `document.querySelector`, `querySelector`, `childNodes.forEach` | Find the widget and inspect its child nodes for the appearance changes. |
| `MutationObserver` | Watches the document for changes and calls `cleanUI` as widget content is added. It is disconnected during cleanup. |
| `addEventListener` / `removeEventListener` | Register and remove the scroll handler that updates `isVisible`. |

The `TranslateElement` configuration sets `pageLanguage` and `defaultLanguage` to `en`, uses `includedLanguages` for the list below, and requests a horizontal inline layout. Google provides the actual translation; the component does not implement its own translation algorithm.

## Configured languages

| Code | Language |
| --- | --- |
| `en` | English |
| `hi` | Hindi |
| `pa` | Punjabi |
| `sa` | Sanskrit |
| `mr` | Marathi |
| `ur` | Urdu |
| `bn` | Bengali |
| `es` | Spanish |
| `ja` | Japanese |
| `ko` | Korean |
| `zh-CN` | Chinese (Simplified) |
| `te` | Telugu |
| `ta` | Tamil |
| `gu` | Gujarati |
| `kn` | Kannada |
| `ml` | Malayalam |
| `or` | Odia |
| `as` | Assamese |
| `ne` | Nepali |
| `fr` | French |
| `de` | German |
| `it` | Italian |
| `ru` | Russian |

To change the configured list, edit `includedLanguages` in `frontend/src/components/GoogleTranslate.jsx`. Available options and translation behavior also depend on Google's widget.
