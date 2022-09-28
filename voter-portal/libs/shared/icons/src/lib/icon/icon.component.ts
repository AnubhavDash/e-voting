import {Component, HostBinding, Input} from '@angular/core';
import {DomSanitizer, SafeHtml} from '@angular/platform-browser';
import bootstrapIcons from 'bootstrap-icons/font/bootstrap-icons.json';
import customIcons from './custom-icons';
import {BootstrapIconName} from './types/bootstrap-icon-name.type';
import {CustomIconName} from './types/custom-icon-name.type';

@Component({
  selector: 'swp-icon',
  templateUrl: './icon.component.html',
  styleUrls: ['./icon.component.scss'],
})
export class IconComponent {
  @Input() name!: BootstrapIconName | CustomIconName;

  @HostBinding('attr.aria-label') @Input() label: string | undefined;

  @HostBinding('attr.role') role = 'img';

  constructor(
    private readonly sanitizer: DomSanitizer
  ) {
  }

  @HostBinding('attr.aria-hidden') get hidden() {
    return String(!this.label);
  }

  get isBootstrapIcon(): boolean {
    return Object.keys(bootstrapIcons).includes(this.name);
  }

  get isCustomIcon(): boolean {
    return Object.keys(customIcons).includes(this.name);
  }

  get customIconPath(): SafeHtml {
    const customIcon = customIcons[this.name as CustomIconName];
    return this.sanitizer.bypassSecurityTrustHtml(customIcon);
  }
}
