package jp.denwa.miccheck;

/** Reject late UI callbacks after the live session has ended. */
final class SessionToken {
  volatile boolean accepting = true;
}
