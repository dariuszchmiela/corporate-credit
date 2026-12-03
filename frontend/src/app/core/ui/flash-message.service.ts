import { Injectable } from '@angular/core';
import { BehaviorSubject, Observable } from 'rxjs';

@Injectable({ providedIn: 'root' })
export class FlashMessageService {
  private readonly current$ = new BehaviorSubject<string | null>(null);

  readonly message$: Observable<string | null> = this.current$.asObservable();

  show(message: string): void {
    this.current$.next(message);
  }

  clear(): void {
    this.current$.next(null);
  }
}
