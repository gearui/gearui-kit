import React, {useLayoutEffect, useState} from "react";
import {createRoot} from "react-dom/client";

function Conversation({left, right, rtl}) {
  const [width, resize] = useState(0);
  const [draft, edit] = useState("");
  useLayoutEffect(() => {
    const observer = new ResizeObserver(([entry]) => resize(entry.contentRect.width));
    observer.observe(document.querySelector("main"));
    return () => observer.disconnect();
  }, []);

  const hinged = left >= 0;
  const leading = rtl ? width - right : left;
  const trailing = rtl ? left : width - right;
  const split = hinged ? leading >= 320 && trailing >= 400 : width >= 720;
  const listWidth = hinged ? leading : 320;
  const detailWidth = split ? (hinged ? trailing : width - 320)
    : hinged ? Math.max(leading, trailing) : width;
  const atStart = !split && hinged && leading > trailing;
  const pane = (start, size) => ({
    position: "absolute", boxSizing: "border-box", width: size,
    [start ? "insetInlineStart" : "insetInlineEnd"]: 0,
  });
  return <section dir={rtl ? "rtl" : "ltr"} data-width={width}>
    {split && <nav style={pane(true, listWidth)}>Conversations</nav>}
    <textarea key="conversation" style={pane(atStart, detailWidth)}
      value={draft} onChange={event => edit(event.target.value)} />
  </section>;
}

const root = createRoot(document.querySelector("main"));
window.arrange = props => root.render(<Conversation {...props} />);
