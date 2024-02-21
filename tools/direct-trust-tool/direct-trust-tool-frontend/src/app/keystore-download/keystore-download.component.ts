/*
 * (c) Copyright 2024 Swiss Post Ltd.
 */
import {Component} from '@angular/core';
import {CommonModule} from '@angular/common';
import {PhaseService} from "../phase.service";
import {FormBuilder, FormGroup, FormsModule, ReactiveFormsModule, Validators} from "@angular/forms";

@Component({
  selector: 'app-keystore-download',
  standalone: true,
  imports: [CommonModule, FormsModule, ReactiveFormsModule],
  templateUrl: './keystore-download.component.html',
  styleUrl: './keystore-download.component.css'
})
export class KeystoreDownloadComponent {

  downloadForm: FormGroup;

  constructor(private fb: FormBuilder, public phase: PhaseService) {

    this.downloadForm = this.fb.group({
      customSuffix: ['', [Validators.pattern(/[a-zA-Z0-9_]*/)]],
    });
  }

  downloadKeystores() {
    this.phase.downloadKeyStores(this.downloadForm.get('customSuffix')?.value);
  }
}
