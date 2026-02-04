import { useRef, useEffect } from 'react';
import { Editor, rootCtx, defaultValueCtx, editorViewOptionsCtx } from '@milkdown/core';
import { commonmark } from '@milkdown/preset-commonmark';
import { gfm } from '@milkdown/preset-gfm';
import { Milkdown, MilkdownProvider, useEditor } from '@milkdown/react';
import { listener, listenerCtx } from '@milkdown/plugin-listener';

import './milkdown.css';

interface MilkdownEditorProps {
   value: string;
   onChange: (value: string) => void;
   readOnly?: boolean;
   placeholder?: string;
}

const MilkdownEditorInner = ({ value, onChange, readOnly = false }: MilkdownEditorProps) => {
   // useRef로 콜백 저장하여 stale closure 방지
   const onChangeRef = useRef(onChange);

   useEffect(() => {
      onChangeRef.current = onChange;
   }, [onChange]);

   useEditor((root) =>
      Editor.make()
         .config((ctx) => {
            ctx.set(rootCtx, root);
            ctx.set(defaultValueCtx, value);
            ctx.set(editorViewOptionsCtx, { editable: () => !readOnly });

            // Listen for changes
            const listenerManager = ctx.get(listenerCtx);
            listenerManager.markdownUpdated((_, markdown) => {
               onChangeRef.current(markdown);
            });
         })
         .use(commonmark)
         .use(gfm)
         .use(listener),
      [readOnly]  // value 제거 - 초기값만 사용, 이후 에디터가 자체 관리
   );

   return <Milkdown />;
};

const MilkdownEditor = (props: MilkdownEditorProps) => {
   return (
      <MilkdownProvider>
         <div className={`milkdown-wrapper ${props.readOnly ? 'read-only' : ''}`}>
            <MilkdownEditorInner {...props} />
         </div>
      </MilkdownProvider>
   );
};

export default MilkdownEditor;
