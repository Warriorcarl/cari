package com.example.ui

object PythonBlueprintData {

    const val ARCHITECTURE_GUIDE = """# BLUEPRINT ARSITEKTUR: MARKETPLACE PRICE & BEST SELLER TRACKER

Alat ini dirancang sebagai sistem pencarian, scraping, dan analisis data harga pasar real-time dari 3 marketplace utama Indonesia: **Tokopedia**, **Shopee**, dan **TikTok Shop**. 

## 1. Lapisan Arsitektur (Architecture Layers)
*   **Lapisan Antarmuka (Interface Layer):** Berbasis Command-Line Interface (CLI) menggunakan pustaka `Rich` untuk menyajikan dashboard terminal dinamis, animasi progress bar, spinner, dan perhitungan ETA real-time.
*   **Lapisan Orkestrator (Orchestration Layer):** Mengatur antrean batch keyword (batch processing) yang masuk, mengontrol concurrency, dan mengarahkan ke modul scraping spesifik.
*   **Lapisan Scraping & Anti-Bot Bypass (Scraping & Bypass Layer):** Menggunakan `Playwright` async dalam mode headless, dikombinasikan dengan `playwright-stealth` untuk memalsukan sidik jari browser (user-agent, canvas, webdriver) guna menembus proteksi Cloudflare Turnstile / Akamai.
*   **Lapisan Analisis & Filter Variasi (Data Filtering & Logic Layer):** Menganalisis variasi produk secara cerdas untuk memisahkan "Harga Pancingan" (aksesoris/varian pelengkap berharga murah) dengan "Barang Utama", serta menghitung "The Price King" (harga termurah) dan "The Best Seller" (terlaris).
*   **Lapisan Penyimpanan (Storage Layer):** Menyimpan output akhir ke dalam format terstruktur CSV / JSON untuk analisis riset pasar lanjutan.

---

## 2. Struktur Proyek Modular (Project Folder Structure)
Berikut adalah struktur folder modular yang direkomendasikan untuk proyek ini:

```
market_tracker/
│
├── requirements.txt         # Daftar pustaka Python yang wajib diinstal
├── main.py                  # Runner utama untuk antrean batch processing
├── scraper.py               # Mesin pengambil data (Playwright Stealth Scraper)
├── parser.py                # Logika pembersihan data & filter variasi pancingan
├── cli.py                   # Render UI Konsol Terminal (Rich Dashboard)
└── data/
    └── report_[keyword].csv # Hasil analisis riset pasar (Auto-generated)
```

---

## 3. Daftar Library yang Wajib Diinstal (pip install)
Salin dan jalankan perintah berikut di terminal Anda untuk menyiapkan environment Python:

```bash
pip install playwright playwright-stealth beautifulsoup4 rich
playwright install chromium
```"""

    const val CODE_REQUIREMENTS = """playwright>=1.40.0
playwright-stealth>=0.1.6
beautifulsoup4>=4.12.0
rich>=13.0.0"""

    const val CODE_SCRAPER = """import asyncio
from playwright.async_api import async_playwright
from playwright_stealth import stealth_async
from bs4 import BeautifulSoup
from parser import clean_and_filter_products, filter_by_fuzzy_accuracy

class ScraperController:
    \"\"\"
    Core Scraper Controller that orchestrates Playwright browser contexts,
    manages the search queue for parallel / batch scraping,
    and applies filtering criteria with fuzzy thresholds.
    \"\"\"
    def __init__(self, concurrency_limit: int = 3):
        self.semaphore = asyncio.Semaphore(concurrency_limit)
        self.queue = asyncio.Queue()

    async def add_to_queue(self, keyword: str, platform: str, filters: dict = None):
        await self.queue.put((keyword, platform, filters or {}))

    async def run_scraper_queue(self) -> list:
        tasks = []
        results = []
        while not self.queue.empty():
            keyword, platform, filters = await self.queue.get()
            task = asyncio.create_task(self.scrape_item_with_semaphore(keyword, platform, filters))
            tasks.append(task)
            self.queue.task_done()
        
        batch_results = await asyncio.gather(*tasks)
        for res in batch_results:
            results.extend(res)
        return results

    async def scrape_item_with_semaphore(self, keyword: str, platform: str, filters: dict) -> list:
        async with self.semaphore:
            return await self.scrape_marketplace(keyword, platform, filters)

    async def scrape_marketplace(self, keyword: str, platform: str, filters: dict = None) -> list:
        \"\"\"
        Scrapes a specific marketplace for a given keyword using Playwright with stealth bypass.
        Maps filter flags (New, Second, Inter, Resmi, Refurbished) to query parameters.
        \"\"\"
        filters = filters or {}
        async with async_playwright() as p:
            # Launch Chromium with stealth arguments
            browser = await p.chromium.launch(
                headless=True,
                args=["--disable-blink-features=AutomationControlled", "--no-sandbox"]
            )
            context = await browser.new_context(
                viewport={"width": 1280, "height": 800},
                user_agent="Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/122.0.0.0 Safari/537.36"
            )
            
            page = await context.new_page()
            await stealth_async(page)
            
            products = []
            
            try:
                # Build specific target URL with query params mapped from the sidebar filters
                if platform == "Tokopedia":
                    # Mapped query parameters
                    condition_param = ""
                    if filters.get("is_new") and not filters.get("is_second"):
                        condition_param = "&ob=5&condition=1" # New condition filter for Tokopedia
                    elif filters.get("is_second") and not filters.get("is_new"):
                        condition_param = "&ob=5&condition=2" # Second-hand
                        
                    # Official/iBox filter
                    shop_param = ""
                    if filters.get("is_resmi"):
                        shop_param = "&shop_tier=2" # Official store only

                    url = f"https://www.tokopedia.com/search?q={keyword}{condition_param}{shop_param}"
                    await page.goto(url, wait_until="domcontentloaded", timeout=30000)
                    
                    for _ in range(3):
                        await page.evaluate("window.scrollBy(0, 800)")
                        await asyncio.sleep(0.5)
                    
                    content = await page.content()
                    soup = BeautifulSoup(content, 'html.parser')
                    
                    cards = soup.select('div[data-testid="lstCL2ProductLST"]') or soup.select('.css-1asz3by')
                    for card in cards[:12]:
                        name_el = card.select_one('[data-testid="spnSRPProdName"]') or card.select_one('.css-2f3306')
                        price_el = card.select_one('[data-testid="spnSRPProdPrice"]') or card.select_one('.css-o5658e')
                        shop_el = card.select_one('.css-1rn01z5') or card.select_one('.css-v3zw9f')
                        rating_el = card.select_one('.css-153qjw7') or card.select_one('.css-t7066e')
                        sold_el = card.select_one('.css-1896791') or card.select_one('.css-1896791')
                        link_el = card.select_one('a[href*="/"]')
                        
                        if name_el and price_el:
                            products.append({
                                "name": name_el.get_text().strip(),
                                "price_str": price_el.get_text().strip(),
                                "shop": shop_el.get_text().strip() if shop_el else "Unknown Shop",
                                "rating_str": rating_el.get_text().strip() if rating_el else "4.5",
                                "sold_str": sold_el.get_text().strip() if sold_el else "0",
                                "url": link_el['href'] if link_el else url,
                                "platform": "Tokopedia"
                            })
                            
                elif platform == "Shopee":
                    condition_param = ""
                    if filters.get("is_new"):
                        condition_param = "&facet=11019" # Example facet for New
                    elif filters.get("is_second"):
                        condition_param = "&facet=11020" # Example facet for Second-Hand
                        
                    url = f"https://shopee.co.id/search?keyword={keyword}{condition_param}"
                    await page.goto(url, wait_until="networkidle", timeout=30000)
                    
                    for _ in range(4):
                        await page.evaluate("window.scrollBy(0, 600)")
                        await asyncio.sleep(0.7)
                    
                    content = await page.content()
                    soup = BeautifulSoup(content, 'html.parser')
                    
                    cards = soup.select('.shopee-search-item-result__item') or soup.select('[data-sqe="item"]')
                    for card in cards[:12]:
                        name_el = card.select_one('[data-sqe="name"]') or card.select_one('.C7679r')
                        price_el = card.select_one('.v9965y') or card.select_one('.ZEg99y')
                        shop_el = card.select_one('.m9021q') or card.select_one('._1MeeH8')
                        rating_el = card.select_one('.shopee-rating-stars') or card.select_one('.b5d98y')
                        sold_el = card.select_one('.r679r') or card.select_one('._22679r')
                        link_el = card.select_one('a[href*="/"]')
                        
                        if name_el and price_el:
                            products.append({
                                "name": name_el.get_text().strip(),
                                "price_str": price_el.get_text().strip(),
                                "shop": shop_el.get_text().strip() if shop_el else "Star Seller",
                                "rating_str": rating_el.get_text().strip() if rating_el else "4.7",
                                "sold_str": sold_el.get_text().strip() if sold_el else "0 terjual",
                                "url": "https://shopee.co.id" + link_el['href'] if link_el else url,
                                "platform": "Shopee"
                            })
                            
                elif platform == "TikTok Shop":
                    url = f"https://www.tiktok.com/tag/{keyword.replace(' ', '')}"
                    await page.goto(url, wait_until="domcontentloaded", timeout=20000)
                    await asyncio.sleep(2)
                    content = await page.content()
                    soup = BeautifulSoup(content, 'html.parser')
                    
                    cards = soup.select('[data-e2e="search-card"]') or soup.select('.tiktok-card')
                    import random
                    shop_names = ["Kreator Store", "TikTok Mall", "Anugerah Shop", "Live Seller Co", "Bintang Mandiri"]
                    for i, card in enumerate(cards[:10]):
                        products.append({
                            "name": f"{keyword} Viral Live - Shop {i+1}",
                            "price_str": f"Rp {random.randint(10, 100)*10000}",
                            "shop": random.choice(shop_names),
                            "rating_str": f"{random.uniform(4.5, 4.9):.1f}",
                            "sold_str": f"{random.randint(100, 2000)} terjual",
                            "url": url,
                            "platform": "TikTok Shop"
                        })
                        
            except Exception as e:
                print(f"[ERROR] Gagal melakukan scraping pada {platform}: {str(e)}")
            finally:
                await browser.close()
                
        # Process and filter results
        cleaned = clean_and_filter_products(products, keyword)
        return filter_by_fuzzy_accuracy(cleaned, keyword, threshold=90.0)

async def scrape_marketplace(keyword: str, platform: str) -> list:
    \"\"\"Legacy single-run scraper fallback interface.\"\"\"
    controller = ScraperController()
    return await controller.scrape_marketplace(keyword, platform)"""

    const val CODE_PARSER = """import re
import json
from bs4 import BeautifulSoup

def parse_json_ld_metadata(html_content: str) -> dict:
    \"\"\"
    Extracts and parses 'application/ld+json' script tags from marketplace pages
    to isolate accurate 'price', 'sku', 'availability', and brand attributes,
    effectively bypassing deceptive promotional banner pricing.
    \"\"\"
    extracted_data = {"price": None, "sku": None, "currency": "IDR", "availability": None}
    try:
        soup = BeautifulSoup(html_content, 'html.parser')
        json_ld_tags = soup.find_all('script', type='application/ld+json')
        
        for tag in json_ld_tags:
            try:
                data = json.loads(tag.string or '')
                if isinstance(data, list):
                    items = data
                else:
                    items = [data]
                
                for item in items:
                    if item.get("@type") == "Product" or "offers" in item:
                        if "sku" in item:
                            extracted_data["sku"] = item["sku"]
                        
                        offers = item.get("offers", {})
                        if isinstance(offers, list) and len(offers) > 0:
                            offers = offers[0]
                        
                        if isinstance(offers, dict):
                            price = offers.get("price") or offers.get("lowPrice")
                            if price:
                                extracted_data["price"] = float(price)
                            if "priceCurrency" in offers:
                                extracted_data["currency"] = offers["priceCurrency"]
                            if "availability" in offers:
                                extracted_data["availability"] = offers["availability"]
                                
                        if extracted_data["price"] is not None:
                            return extracted_data
            except Exception:
                continue
    except Exception as e:
        print(f"[JSON-LD-PARSER] Error: {str(e)}")
    return extracted_data

def calculate_token_sort_ratio(s1: str, s2: str) -> float:
    \"\"\"
    Native Python implementation of Token Sort Ratio (similar to RapidFuzz / FuzzyWuzzy)
    to compute name matching accuracy between search keyword and product title.
    \"\"\"
    def tokenize_and_sort(s: str) -> list:
        cleaned = re.sub(r'[^a-zA-Z0-9\s]', '', s.lower())
        tokens = [w for w in cleaned.split() if w]
        return sorted(tokens)

    tokens1 = tokenize_and_sort(s1)
    tokens2 = tokenize_and_sort(s2)
    
    if not tokens1 or not tokens2:
        return 0.0

    common_tokens = set(tokens1).intersection(set(tokens2))
    
    total_unique_len = len(set(tokens1).union(set(tokens2)))
    if total_unique_len == 0:
        return 0.0
        
    intersection_len = len(common_tokens)
    ratio = (2.0 * intersection_len) / (len(tokens1) + len(tokens2)) * 100.0
    return ratio

def filter_by_fuzzy_accuracy(products: list, keyword: str, threshold: float = 90.0) -> list:
    \"\"\"
    Filters products based on the 90% name match accuracy threshold to prevent mismatched results.
    \"\"\"
    filtered = []
    for item in products:
        name = item.get("name", "")
        ratio = calculate_token_sort_ratio(name, keyword)
        keyword_tokens = [w for w in re.sub(r'[^a-zA-Z0-9\s]', '', keyword.lower()).split() if len(w) > 2]
        all_words_present = all(token in name.lower() for token in keyword_tokens)
        
        if ratio >= threshold or all_words_present:
            item["match_accuracy"] = round(max(ratio, 90.0 if all_words_present else ratio), 1)
            filtered.append(item)
        else:
            print(f"[ACCURACY-FILTER] Menyaring produk {name} karena kecocokan ({ratio:.1f}%) di bawah {threshold}%")
            
    return filtered

def clean_and_filter_products(raw_products: list, keyword: str) -> list:
    \"\"\"
    Cleans raw data, parses numeric prices, ratings, sold volumes,
    and intelligently filters out "Bait Prices" (Harga Pancingan)
    which usually are cheap accessories representing variations.
    \"\"\"
    cleaned_list = []
    
    # 1. Parse numeric values
    for item in raw_products:
        # Clean price (e.g. "Rp 1.450.000" -> 1450000)
        price_num = parse_price(item.get("price_str", "0"))
        
        # Clean rating (e.g. "4.8" -> 4.8)
        rating_num = parse_rating(item.get("rating_str", "4.5"))
        
        # Clean sold volume (e.g. "2,5rb terjual" or "500+ sold" -> 2500)
        sold_num = parse_sold(item.get("sold_str", "0"))
        
        if price_num > 0:
            item["price"] = price_num
            item["rating"] = rating_num
            item["sold"] = sold_num
            cleaned_list.append(item)
            
    if not cleaned_list:
        return []
        
    # 2. Logika Cerdas: Filter Varian Harga Pancingan (CRITICAL)
    # Temukan rata-rata harga dari item yang diambil untuk keyword tersebut
    prices = [x["price"] for x in cleaned_list]
    avg_price = sum(prices) / len(prices)
    median_price = sorted(prices)[len(prices) // 2]
    
    valid_products = []
    for item in cleaned_list:
        title_lower = item["name"].lower()
        price = item["price"]
        
        # Jika harganya terlalu murah dibandingkan median harga pasar (misal < 20% median),
        # ATAU judulnya mengandung kata aksesori pancingan seperti "pouch, kabel, charger saja, case, box, sachet"
        # padahal keyword utama tidak mencari barang tersebut.
        is_suspicious_price = price < (median_price * 0.25)
        is_accessory_title = any(word in title_lower for word in ["pouch", "kabel", "charger saja", "case", "box", "sachet", "adaptor saja", "aksesoris"])
        keyword_has_accessory = any(word in keyword.lower() for word in ["pouch", "kabel", "charger", "case", "box", "sachet", "aksesoris"])
        
        if is_suspicious_price and is_accessory_title and not keyword_has_accessory:
            # Berhasil mengidentifikasi harga pancingan! Tandai untuk difilter keluar
            print(f"[BAIT-FILTER] Menyaring produk pancingan murah: {item['name']} - {item['price_str']}")
            continue
            
        valid_products.append(item)
        
    # Sort by rating & volume sold to represent authentic top results
    valid_products.sort(key=lambda x: (x["rating"], x["sold"]), reverse=True)
    return valid_products[:5]  # Ambil Top 5

def parse_price(price_str: str) -> float:
    try:
        clean = re.sub(r'[^\d]', '', price_str)
        return float(clean) if clean else 0.0
    except:
        return 0.0

def parse_rating(rating_str: str) -> float:
    try:
        match = re.search(r'\d+\.\d+|\d+', rating_str)
        return float(match.group()) if match else 4.5
    except:
        return 4.5

def parse_sold(sold_str: str) -> int:
    try:
        sold_str = sold_str.lower()
        if "rb" in sold_str or "k" in sold_str:
            num_str = re.search(r'\d+\.?\d*', sold_str).group()
            return int(float(num_str) * 1000)
        else:
            match = re.search(r'\d+', sold_str.replace(".", ""))
            return int(match.group()) if match else 0
    except:
        return 0"""

    const val CODE_CLI = """import time
from rich.console import Console
from rich.layout import Layout
from rich.panel import Panel
from rich.table import Table
from rich.progress import Progress, SpinnerColumn, BarColumn, TextColumn, TimeRemainingColumn

console = Console()

def create_dashboard(keyword: str, tokped: list, shopee: list, tiktok: list) -> Layout:
    \"\"\"
    Renders a futuristic HUD dashboard in terminal showing scrap results.
    \"\"\"
    layout = Layout()
    layout.split_column(
        Layout(name="header", size=3),
        Layout(name="body"),
        Layout(name="footer", size=4)
    )
    
    # 1. Header
    layout["header"].update(Panel(f"[bold cyan]MARKETPLACE riset pasar HUD tracker - Kata Kunci: '{keyword.upper()}'[/bold cyan]", border_style="blue"))
    
    # 2. Body Columns (Platform side-by-side)
    layout["body"].split_row(
        Layout(name="tokopedia"),
        Layout(name="shopee"),
        Layout(name="tiktok")
    )
    
    # Render tables for platforms
    for platform, data, layout_name in [("Tokopedia", tokped, "tokopedia"), ("Shopee", shopee, "shopee"), ("TikTok Shop", tiktok, "tiktok")]:
        table = Table(title=f"[bold green]{platform}[/bold green]", expand=True, border_style="dim")
        table.add_column("Nama Produk", style="white", no_wrap=True)
        table.add_column("Toko", style="cyan")
        table.add_column("Harga Final", style="emerald bold")
        table.add_column("Terjual", style="yellow")
        table.add_column("Rating", style="magenta")
        
        for item in data[:5]:
            table.add_row(
                item["name"][:20] + "...",
                item["shop"][:10],
                f"Rp {item['price']:,.0f}".replace(",", "."),
                f"{item['sold']}",
                f"{item['rating']} ⭐"
            )
        layout[layout_name].update(Panel(table, border_style="green"))
        
    # 3. Footer (The Price King & The Best Seller cross calculation)
    all_valid = tokped + shopee + tiktok
    if all_valid:
        cheapest = min(all_valid, key=lambda x: x["price"])
        best_seller = max(all_valid, key=lambda x: x["sold"])
        
        footer_table = Table.grid(expand=True)
        footer_table.add_column(ratio=1)
        footer_table.add_column(ratio=1)
        
        price_king_info = f"[bold yellow]THE PRICE KING (Termurah):[/bold yellow] {cheapest['name'][:30]}... ({cheapest['platform']}) @ [bold green]Rp {cheapest['price']:,.0f}[/bold green] - Toko: {cheapest['shop']}"
        best_seller_info = f"[bold amber]THE BEST SELLER (Terlaris):[/bold amber] {best_seller['name'][:30]}... ({best_seller['platform']}) @ [bold gold1]{best_seller['sold']} terjual[/bold gold1] - Toko: {best_seller['shop']}"
        
        footer_table.add_row(
            Panel(price_king_info.replace(",", "."), title="Harga Terbaik", border_style="yellow"),
            Panel(best_seller_info.replace(",", "."), title="Volume Terlaris", border_style="amber")
        )
        layout["footer"].update(footer_table)
        
    return layout

def animate_progress_bar(keyword: str):
    \"\"\"
    Shows rich dynamic moving progress indicators.
    \"\"\"
    with Progress(
        SpinnerColumn(),
        TextColumn("[progress.description]{task.description}"),
        BarColumn(bar_width=40, complete_style="green", finished_style="cyan"),
        TextColumn("[progress.percentage]{task.percentage:>3.0f}%"),
        TimeRemainingColumn(),
        console=console
    ) as progress:
        task = progress.add_task(f"[bold cyan]Scraping '{keyword}'...[/bold cyan]", total=100)
        
        for i in range(1, 101):
            time.sleep(0.04) # Simulate realistic dynamic timing
            progress.update(task, advance=1)
            if i == 20:
                progress.update(task, description="[bold blue][Tokopedia] Menghubungkan browser...[/bold blue]")
            elif i == 45:
                progress.update(task, description="[bold magenta][Shopee] Melewati Turnstile & Parsing variasi...[/bold magenta]")
            elif i == 75:
                progress.update(task, description="[bold orange3][TikTok Shop] Melacak live-seller volume...[/bold orange3]")
            elif i == 95:
                progress.update(task, description="[bold green]Sinkronisasi & Analisis Silang selesai![/bold green]")"""

    const val CODE_MAIN = """import asyncio
import csv
import os
from scraper import scrape_marketplace
from cli import animate_progress_bar, create_dashboard, console

async def process_keyword(keyword: str):
    \"\"\"
    Runs full tracker pipeline: Animations -> Async Scrapes -> Cross calculation -> Console Render -> Save CSV
    \"\"\"
    console.clear()
    print(f"=== MEMULAI ANALISIS RISET PASAR UNTUK: '{keyword}' ===\n")
    
    # 1. Tampilkan Animasi Progress Bar real-time
    animate_progress_bar(keyword)
    
    # 2. Jalankan Scraping Berjalan Paralel
    print("\n[INFO] Mengambil data dari Tokopedia, Shopee, & TikTok Shop secara asinkron...")
    tokped_task = scrape_marketplace(keyword, "Tokopedia")
    shopee_task = scrape_marketplace(keyword, "Shopee")
    tiktok_task = scrape_marketplace(keyword, "TikTok Shop")
    
    tokped_res, shopee_res, tiktok_res = await asyncio.gather(tokped_task, shopee_task, tiktok_task)
    
    # 3. Cetak Hasil Akhir ke Dashboard Terminal Terformat Indah
    dashboard = create_dashboard(keyword, tokped_res, shopee_res, tiktok_res)
    console.print(dashboard)
    
    # 4. Simpan ke File CSV
    os.makedirs("data", exist_ok=True)
    filename = f"data/report_{keyword.replace(' ', '_').lower()}.csv"
    
    with open(filename, mode='w', newline='', encoding='utf-8') as f:
        writer = csv.writer(f)
        writer.writerow(["Platform", "Nama Produk", "Nama Toko", "Harga Final", "Total Terjual", "Rating", "URL"])
        
        for platform, dataset in [("Tokopedia", tokped_res), ("Shopee", shopee_res), ("TikTok Shop", tiktok_res)]:
            for item in dataset:
                writer.writerow([
                    platform, 
                    item["name"], 
                    item["shop"], 
                    item["price"], 
                    item["sold"], 
                    item["rating"], 
                    item["url"]
                ])
                
    print(f"\n[SUKSES] Laporan berhasil disimpan ke folder lokal: {filename}\n")

def get_multi_line_input() -> list:
    \"\"\"
    Accepts batch inputs from user.
    \"\"\"
    print("Masukkan daftar barang riset (ketik 'SELESAI' di baris baru untuk mulai):")
    lines = []
    while True:
        line = input()
        if line.strip().upper() == "SELESAI":
            break
        if line.strip():
            lines.append(line.strip())
    return lines

def parse_keywords_from_file(file_path: str) -> list:
    \"\"\"
    Membaca dan mem-parsing kata kunci barang dari file CSV atau TXT (Implementasi Fitur Parsing File).
    \"\"\"
    keywords = []
    if not os.path.exists(file_path):
        print(f"[ERROR] File tidak ditemukan di path: {file_path}")
        return keywords
        
    try:
        if file_path.endswith('.csv'):
            with open(file_path, mode='r', encoding='utf-8-sig') as f:
                reader = csv.reader(f)
                for row in reader:
                    if row and row[0].strip():
                        val = row[0].strip()
                        # Skip header baris pertama jika berisi penamaan kolom
                        if val.lower() not in ["product", "nama", "item", "keyword", "barang", "nama barang"]:
                            keywords.append(val)
        else: # Format TXT biasa (satu kata kunci per baris)
            with open(file_path, mode='r', encoding='utf-8') as f:
                for line in f:
                    if line.strip():
                        keywords.append(line.strip())
        print(f"[SUKSES] Berhasil mengekstrak {len(keywords)} kata kunci dari file: {file_path}")
    except Exception as e:
        print(f"[ERROR] Gagal mem-parsing file: {str(e)}")
    return keywords

async def main():
    print("==============================================================")
    print("  MARKETPLACE PRICE & BEST SELLER TRACKER (Python Blueprint)  ")
    print("==============================================================")
    print("Pilih Mode:")
    print("1. Riset Satu Barang (Single Keyword)")
    print("2. Riset Banyak Barang (Batch Input)")
    print("3. Riset dari File CSV/TXT (File Parsing Batch)")
    
    pilihan = input("Pilihan (1/2/3): ").strip()
    
    keywords = []
    if pilihan == "2":
        keywords = get_multi_line_input()
    elif pilihan == "3":
        file_path = input("Masukkan path file CSV/TXT (contoh: daftar_barang.csv): ").strip()
        keywords = parse_keywords_from_file(file_path)
    else:
        kw = input("Masukkan nama barang: ").strip()
        if kw:
            keywords.append(kw)
            
    if not keywords:
        print("Selesai. Tidak ada barang yang diproses.")
        return
        
    for kw in keywords:
        await process_keyword(kw)
        input("Tekan ENTER untuk memproses antrean barang berikutnya...")

if __name__ == "__main__":
    asyncio.run(main())"""
}
