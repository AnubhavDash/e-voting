/*
 * (c) Copyright 2024 Swiss Post Ltd.
 */

import {
  EventEmitter,
  Injectable,
  Input,
  Output,
  SimpleChanges,
} from '@angular/core';
import { BoardMember } from '@sdm/shared-util-types';
import { FormControl } from '@angular/forms';

@Injectable({
  providedIn: 'root',
})
export abstract class PasswordService {
  @Input({ required: true }) boardMembers!: BoardMember[];
  @Output() allPasswordsSet = new EventEmitter<string[]>();

  activeMember: BoardMember | undefined;
  passwords = new Map<BoardMember['id'], string>();
  abstract password: FormControl<string>;

  public changeActiveMember(activeMember: BoardMember, members: BoardMember[]) {
    const memberWithoutPassword = members.find(
      (member) => !this.passwords.has(activeMember.id),
    );

    if (!memberWithoutPassword) {
      this.allPasswordsSet.emit(Array.from(this.passwords.values()));
    }

    this.activeMember = memberWithoutPassword;
  }
}
