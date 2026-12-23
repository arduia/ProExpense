# Toast

One short message after an action. States, behaviour and annotations: [screen spec 28](../screens/28-toast-messages.md) (REQ-UI-5).

![Toast](../screenshots/toast.png)

- One bar on every screen: `onSurface` background, `paper` text, radius `shapes.toast` (16dp), at least 52dp tall, 20dp side margins, at most 560dp wide.
- Icon in a 28dp disc says the kind: Done (check), Removed (bin), Archived (box), Problem (warning), Note (info). A failure is always a Problem.
- Text `bodySemiBold`; amount and detail regular in `toastDetail`. The amount never breaks.
- Action: `ProTextAction`, bold, 48dp target; it moves below the text when the text beside it would need more than two lines.

## Use

- `ProToastHost(toast, onDismiss)` over the whole screen; create a `ProToastData` where the event happens, or `remember` it by the event.
- Mark a bar, keypad or button pinned to the bottom with `Modifier.proToastFloor()`; the toast then sits 16dp above it.
- Never add another message bar; `OneToastTest` lists the hosts.
