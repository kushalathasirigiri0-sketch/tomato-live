# Architecture

## Order flow
PLACED -> ACCEPTED (only if paid) -> READY -> PICKED_UP -> DELIVERED. Cancellation is allowed only in early states. Invalid changes return 409.

## Dispatch
A worker runs every second. For each READY order without a rider, it offers the order to the nearest rider who is within 5 km, sent a location in the last 60 seconds and has spare capacity. An offer lasts 30 seconds. After it expires, the next rider is tried.

## No double assignment
Accepting runs in one database transaction that locks the rider row and the order row. It checks that the offer is pending and not expired, the order has no rider and the rider is below capacity. Otherwise it returns 409.

## Repeated requests
The order Idempotency-Key is unique. Payment event IDs are stored, and a repeated event returns 409. The webhook signature (HMAC-SHA256) and timestamp are checked.

## Live tracking and AI
Rider locations are pushed to customers with Server-Sent Events. The AI can only read the order of the customer who asked. If the AI is unavailable, the order status is returned.

## Limitations
- Rider locations and tracking connections are kept in memory, so they are lost on restart and work with one server only. Redis GEO would fix location storage.
- The dispatch queue is database polling, not Redis Streams.
- The tracking stream sends location only, not status or ETA.
- ETA assumes 20 km/h in a straight line.
